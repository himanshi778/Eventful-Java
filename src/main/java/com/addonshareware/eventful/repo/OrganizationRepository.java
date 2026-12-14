package com.addonshareware.eventful.repo;
import com.addonshareware.eventful.model.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface OrganizationRepository extends JpaRepository<Organization,Long> { Optional<Organization> findByEmailIgnoreCase(String email); }
