package com.addonshareware.eventful.repo;
import com.addonshareware.eventful.model.Registration;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
public interface RegistrationRepository extends JpaRepository<Registration,Long> {
    long countByEventId(Long eventId); long countByTicketId(Long ticketId);
    List<Registration> findByEventIdOrderByCreatedAtDesc(Long eventId);
    List<Registration> findTop6ByEventOrganizationIdOrderByCreatedAtDesc(Long organizationId);
    void deleteByEventId(Long eventId);
}
