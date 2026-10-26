package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.content.AdminFaqDTO;
import com.centernit.webportal.dto.content.AdminNewsDTO;
import com.centernit.webportal.dto.content.FaqDTO;
import com.centernit.webportal.dto.content.NewsDTO;
import com.centernit.webportal.dto.content.NewsPageDTO;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.FaqItem;
import com.centernit.webportal.model.News;
import com.centernit.webportal.repository.FaqItemRepository;
import com.centernit.webportal.repository.NewsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/** Новости и FAQ: публичная выдача на языке читателя и управление из админки. */
@Service
@RequiredArgsConstructor
public class ContentService {

    private static final int MAX_PAGE_SIZE = 30;
    private static final String IMAGE_URL_PREFIX = "/api/public/advertisements/images/";

    private final NewsRepository newsRepository;
    private final FaqItemRepository faqRepository;
    private final FileStorageService fileStorage;
    private final AppProperties properties;
    private final Clock clock;

    // ------------------------------------------------------------ новости: публично

    @Transactional(readOnly = true)
    public NewsPageDTO newsPage(int page, int size, Language language) {
        int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<News> result = newsRepository.findByPublishedTrueOrderByPublishedAtDesc(PageRequest.of(Math.max(page, 0), pageSize));
        return new NewsPageDTO(
                result.getContent().stream().map(n -> toDto(n, language, false)).collect(Collectors.toList()),
                result.getTotalElements(), result.getNumber(), pageSize);
    }

    @Transactional
    public NewsDTO newsItem(Long id, Language language) {
        News news = newsRepository.findByIdAndPublishedTrue(id)
                .orElseThrow(() -> new NotFoundException("Новость не найдена"));
        newsRepository.incrementViews(id);
        return toDto(news, language, true);
    }

    // ------------------------------------------------------------ новости: админка

    @Transactional(readOnly = true)
    public List<AdminNewsDTO> adminNews() {
        return newsRepository.findAllByOrderByPublishedAtDesc().stream().map(AdminNewsDTO::from).collect(Collectors.toList());
    }

    @Transactional
    public AdminNewsDTO saveNews(Long id, AdminNewsDTO request) {
        News news = id == null ? new News() : getNews(id);
        news.setTitleRu(request.getTitleRu().trim());
        news.setTitleKz(trimToNull(request.getTitleKz()));
        news.setBodyRu(request.getBodyRu());
        news.setBodyKz(request.getBodyKz());
        news.setPublished(request.isPublished());
        if (news.getPublishedAt() == null) {
            news.setPublishedAt(request.getPublishedAt() != null ? request.getPublishedAt() : LocalDateTime.now(clock));
        } else if (request.getPublishedAt() != null) {
            news.setPublishedAt(request.getPublishedAt());
        }
        return AdminNewsDTO.from(newsRepository.save(news));
    }

    @Transactional
    public AdminNewsDTO uploadNewsImage(Long id, MultipartFile image) {
        News news = getNews(id);
        Path stored = fileStorage.store(image, properties.getStorage().getAdsDir(), FileStorageService.IMAGE_EXTENSIONS, "image/");
        deleteImage(news.getImageUrl());
        news.setImageUrl(IMAGE_URL_PREFIX + stored.getFileName());
        return AdminNewsDTO.from(news);
    }

    @Transactional
    public void deleteNews(Long id) {
        News news = getNews(id);
        newsRepository.delete(news);
        deleteImage(news.getImageUrl());
    }

    // ------------------------------------------------------------ FAQ

    @Transactional(readOnly = true)
    public List<FaqDTO> faq(Language language) {
        return faqRepository.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(f -> new FaqDTO(f.getId(),
                        pick(language, f.getQuestionRu(), f.getQuestionKz()),
                        pick(language, f.getAnswerRu(), f.getAnswerKz())))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AdminFaqDTO> adminFaq() {
        return faqRepository.findAllByOrderBySortOrderAscIdAsc().stream().map(AdminFaqDTO::from).collect(Collectors.toList());
    }

    @Transactional
    public AdminFaqDTO saveFaq(Long id, AdminFaqDTO request) {
        FaqItem item = id == null ? new FaqItem()
                : faqRepository.findById(id).orElseThrow(() -> new NotFoundException("Вопрос не найден"));
        item.setQuestionRu(request.getQuestionRu().trim());
        item.setQuestionKz(trimToNull(request.getQuestionKz()));
        item.setAnswerRu(request.getAnswerRu().trim());
        item.setAnswerKz(trimToNull(request.getAnswerKz()));
        item.setSortOrder(request.getSortOrder());
        return AdminFaqDTO.from(faqRepository.save(item));
    }

    @Transactional
    public void deleteFaq(Long id) {
        faqRepository.deleteById(id);
    }

    // ------------------------------------------------------------ helpers

    private NewsDTO toDto(News n, Language language, boolean withBody) {
        return NewsDTO.builder()
                .id(n.getId())
                .title(pick(language, n.getTitleRu(), n.getTitleKz()))
                .body(withBody ? pick(language, n.getBodyRu(), n.getBodyKz()) : null)
                .imageUrl(n.getImageUrl())
                .publishedAt(n.getPublishedAt())
                .views(n.getViews())
                .build();
    }

    /** Казахский текст, если он есть, иначе русский. */
    private static String pick(Language language, String ru, String kz) {
        return language == Language.KZ && StringUtils.hasText(kz) ? kz : ru;
    }

    private News getNews(Long id) {
        return newsRepository.findById(id).orElseThrow(() -> new NotFoundException("Новость не найдена"));
    }

    private void deleteImage(String imageUrl) {
        if (imageUrl != null && imageUrl.startsWith(IMAGE_URL_PREFIX)) {
            String fileName = Paths.get(imageUrl.substring(IMAGE_URL_PREFIX.length())).getFileName().toString();
            fileStorage.deleteQuietly(Paths.get(properties.getStorage().getAdsDir()).resolve(fileName).toString());
        }
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
