package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.course.AdvertisementDTO;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Advertisement;
import com.centernit.webportal.repository.AdvertisementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdvertisementService {

    private static final String IMAGE_URL_PREFIX = "/api/public/advertisements/images/";

    private final AdvertisementRepository repository;
    private final FileStorageService fileStorage;
    private final AppProperties properties;

    @Transactional(readOnly = true)
    public List<AdvertisementDTO> getActive() {
        return repository.findByActiveTrueOrderByCreatedAtDesc().stream()
                .map(AdvertisementDTO::from).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AdvertisementDTO> getAll() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(AdvertisementDTO::from).collect(Collectors.toList());
    }

    @Transactional
    public AdvertisementDTO create(String title, String description, String linkUrl, MultipartFile image) {
        boolean hasImage = image != null && !image.isEmpty();
        if (!hasImage && !StringUtils.hasText(title)) {
            throw new BadRequestException("Баннер должен содержать изображение или заголовок");
        }
        Advertisement ad = new Advertisement();
        ad.setTitle(trimToNull(title));
        ad.setDescription(trimToNull(description));
        ad.setLinkUrl(validateLink(linkUrl));
        ad.setActive(true);
        ad.setCreatedAt(LocalDateTime.now());
        if (hasImage) {
            Path stored = fileStorage.store(image, properties.getStorage().getAdsDir(),
                    FileStorageService.IMAGE_EXTENSIONS, "image/");
            ad.setImageUrl(IMAGE_URL_PREFIX + stored.getFileName());
        }
        return AdvertisementDTO.from(repository.save(ad));
    }

    @Transactional
    public List<AdvertisementDTO> setActive(Long id, boolean active) {
        Advertisement ad = repository.findById(id).orElseThrow(() -> new NotFoundException("Баннер не найден"));
        ad.setActive(active);
        return getAll();
    }

    @Transactional
    public List<AdvertisementDTO> delete(Long id) {
        Advertisement ad = repository.findById(id).orElseThrow(() -> new NotFoundException("Баннер не найден"));
        repository.delete(ad);
        if (ad.getImageUrl() != null && ad.getImageUrl().startsWith(IMAGE_URL_PREFIX)) {
            String fileName = ad.getImageUrl().substring(IMAGE_URL_PREFIX.length());
            fileStorage.deleteQuietly(Paths.get(properties.getStorage().getAdsDir()).resolve(fileName).toString());
        }
        return getAll();
    }

    /** Только http(s)-ссылки: «javascript:...» в href баннера — это XSS. */
    private static String validateLink(String link) {
        String value = trimToNull(link);
        if (value == null) {
            return null;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) {
            throw new BadRequestException("Ссылка должна начинаться с http:// или https://");
        }
        return value;
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
