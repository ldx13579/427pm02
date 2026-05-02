package com.aqi.repository;

import com.aqi.model.UserCommuteRoute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserCommuteRouteRepository extends JpaRepository<UserCommuteRoute, Long> {

    Optional<UserCommuteRoute> findByRouteCode(String routeCode);

    List<UserCommuteRoute> findByUserId(String userId);

    List<UserCommuteRoute> findByUserIdAndIsActiveTrue(String userId);

    Optional<UserCommuteRoute> findByUserIdAndIsPreferredTrue(String userId);

    @Query("SELECT r FROM UserCommuteRoute r WHERE " +
           "r.userId = :userId AND " +
           "r.isActive = true " +
           "ORDER BY r.isPreferred DESC, r.createdAt ASC")
    List<UserCommuteRoute> findActiveRoutesByUserId(@Param("userId") String userId);

    @Query("SELECT COUNT(r) FROM UserCommuteRoute r WHERE r.userId = :userId AND r.isActive = true")
    long countActiveByUserId(@Param("userId") String userId);

    @Query("SELECT r FROM UserCommuteRoute r WHERE " +
           "r.userId = :userId AND " +
           "r.routeType = :routeType AND " +
           "r.isActive = true")
    List<UserCommuteRoute> findByUserIdAndRouteType(
            @Param("userId") String userId,
            @Param("routeType") UserCommuteRoute.RouteType routeType
    );

    @Query("SELECT r FROM UserCommuteRoute r WHERE " +
           "r.startLatitude BETWEEN :latMin AND :latMax AND " +
           "r.startLongitude BETWEEN :lngMin AND :lngMax AND " +
           "r.isActive = true")
    List<UserCommuteRoute> findRoutesInStartArea(
            @Param("latMin") Double latMin,
            @Param("latMax") Double latMax,
            @Param("lngMin") Double lngMin,
            @Param("lngMax") Double lngMax
    );

    boolean existsByRouteCode(String routeCode);

    void deleteByUserId(String userId);

    @Query("SELECT r FROM UserCommuteRoute r WHERE r.isActive = true")
    List<UserCommuteRoute> findActiveRoutes();
}
