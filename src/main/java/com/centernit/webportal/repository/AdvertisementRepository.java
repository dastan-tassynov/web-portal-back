package com.centernit.webportal.repository;

import com.centernit.webportal.model.Advertisement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
@Repository
public interface AdvertisementRepository extends JpaRepository<Advertisement, Long>{
    // Получить всю рекламу, которая должна отображаться на фронте прямо сейчас
    List<Advertisement> findByActiveTrueOrderByCreatedAtDesc();
}
