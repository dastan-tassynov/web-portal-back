package com.centernit.webportal.controller;

import com.centernit.webportal.dto.course.AdvertisementDTO;
import com.centernit.webportal.service.AdvertisementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin/advertisements")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
@RequiredArgsConstructor
public class AdminAdvertisementController {

    private final AdvertisementService advertisementService;

    @GetMapping("/all")
    public List<AdvertisementDTO> all() {
        return advertisementService.getAll();
    }

    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AdvertisementDTO create(@RequestParam(value = "title", required = false) String title,
                                   @RequestParam(value = "description", required = false) String description,
                                   @RequestParam(value = "linkUrl", required = false) String linkUrl,
                                   @RequestPart(value = "image", required = false) MultipartFile image) {
        return advertisementService.create(title, description, linkUrl, image);
    }

    @PutMapping("/{id}/toggle")
    public List<AdvertisementDTO> toggle(@PathVariable Long id, @RequestParam boolean active) {
        return advertisementService.setActive(id, active);
    }

    @DeleteMapping("/{id}")
    public List<AdvertisementDTO> delete(@PathVariable Long id) {
        return advertisementService.delete(id);
    }
}
