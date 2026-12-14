package com.addonshareware.eventful.repo;
import com.addonshareware.eventful.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TicketRepository extends JpaRepository<Ticket,Long> { List<Ticket> findByEventIdAndActiveTrueOrderById(Long eventId); List<Ticket> findByEventIdOrderById(Long eventId); void deleteByEventId(Long eventId); }
