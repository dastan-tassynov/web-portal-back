package com.centernit.webportal.service;

import com.centernit.webportal.exception.ApiException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.LessonVideo;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.LessonVideoRepository;
import com.centernit.webportal.repository.UserRepository;
import com.centernit.webportal.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;

/**
 * Отдача видео урока. Тег &lt;video&gt; не умеет слать заголовок Authorization, поэтому
 * ссылка содержит короткоживущий токен, выданный на конкретный урок конкретному пользователю.
 * Доступ к курсу проверяется повторно при каждом запросе.
 */
@Service
@RequiredArgsConstructor
public class LessonVideoService {

    private final LessonVideoRepository videoRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final CourseAccessService accessService;

    @Transactional(readOnly = true)
    public VideoFile open(Long lessonId, String token) {
        String username = jwtService.parseStreamToken(token, lessonId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Ссылка на видео недействительна или устарела"));
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Требуется авторизация"));

        LessonVideo video = videoRepository.findByLessonId(lessonId)
                .orElseThrow(() -> new NotFoundException("Видео не найдено"));
        accessService.requireAccess(user, video.getLesson().getSubject());

        File file = new File(video.getFilePath());
        if (!file.isFile()) {
            throw new NotFoundException("Видео не найдено");
        }
        return new VideoFile(new FileSystemResource(file), video.getContentType());
    }

    public static final class VideoFile {
        private final Resource resource;
        private final String contentType;

        public VideoFile(Resource resource, String contentType) {
            this.resource = resource;
            this.contentType = contentType;
        }

        public Resource getResource() {
            return resource;
        }

        public String getContentType() {
            return contentType;
        }
    }
}
