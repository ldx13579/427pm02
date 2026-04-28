package com.aqi.repository;

import com.aqi.model.UserHealthProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserHealthProfileRepository extends JpaRepository<UserHealthProfile, Long> {
    
    Optional<UserHealthProfile> findByUserId(String userId);
    
    List<UserHealthProfile> findByRegionCode(String regionCode);
    
    @Query("SELECT u FROM UserHealthProfile u WHERE u.hasRespiratoryDisease = true")
    List<UserHealthProfile> findByHasRespiratoryDiseaseTrue();
    
    @Query("SELECT u FROM UserHealthProfile u WHERE u.hasAllergy = true")
    List<UserHealthProfile> findByHasAllergyTrue();
    
    @Query("SELECT u FROM UserHealthProfile u WHERE " +
           "u.regionCode = :regionCode AND " +
           "(u.hasRespiratoryDisease = true OR u.hasAllergy = true)")
    List<UserHealthProfile> findSensitiveUsersByRegionCode(@Param("regionCode") String regionCode);
    
    @Query("SELECT COUNT(u) FROM UserHealthProfile u WHERE " +
           "u.regionCode = :regionCode AND u.hasRespiratoryDisease = true")
    long countRespiratoryDiseaseUsersByRegionCode(@Param("regionCode") String regionCode);
    
    @Query("SELECT COUNT(u) FROM UserHealthProfile u WHERE " +
           "u.regionCode = :regionCode AND u.hasAllergy = true")
    long countAllergyUsersByRegionCode(@Param("regionCode") String regionCode);
    
    boolean existsByUserId(String userId);
    
    void deleteByUserId(String userId);
}
