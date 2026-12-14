package com.addonshareware.eventful.repo;
import com.addonshareware.eventful.model.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface EventRepository extends JpaRepository<Event,Long> {
    Optional<Event> findBySlug(String slug);
    List<Event> findByOrganizationIdOrderByEventDateAsc(Long organizationId);
    Optional<Event> findByIdAndOrganizationId(Long id, Long organizationId);
    boolean existsBySlug(String slug);
}
