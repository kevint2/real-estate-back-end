package com.realestate.websiteMethods;

import com.realestate.DataObjects.Agency.AgencyDTO;
import com.realestate.DataObjects.Agency.EmailRequest;
import com.realestate.DataObjects.User.SpecialtyDto;
import com.realestate.Services.AgencyService;
import com.realestate.Services.MailService;
import com.realestate.websiteMethods.PublicWebsiteDto.*;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicWebsiteController {

    private final PublicWebsiteService publicWebsiteService;
    private final AgencyService agencyService;
    private final MailService emailService;

    @GetMapping("/agency/{agencyId}")
    public AgencyDTO getAgency(@PathVariable Long agencyId) {
        return agencyService.getAgency(agencyId);
    }

    @GetMapping("/site-data")
    public PublicSiteDataResponse getSiteData(@RequestParam Long agencyId) {
        return publicWebsiteService.getSiteData(agencyId);
    }

    @GetMapping("/properties")
    public List<PublicPropertyDto> getProperties(
            @RequestParam Long agencyId,
            @RequestParam(required = false) Long agentId) {
        return publicWebsiteService.getProperties(agencyId, agentId);
    }

    @GetMapping("/properties/{id}")
    public PublicPropertyDto getProperty(
            @PathVariable Long id,
            @RequestParam Long agencyId) {
        return publicWebsiteService.getProperty(agencyId, id);
    }

    @GetMapping("/agents")
    public List<PublicAgentDto> getAgents(@RequestParam Long agencyId) {
        return publicWebsiteService.getAgents(agencyId);
    }

    @GetMapping("/agents/{id}")
    public PublicAgentDto getAgent(
            @PathVariable Long id,
            @RequestParam Long agencyId) {
        return publicWebsiteService.getAgent(agencyId, id);
    }

    @GetMapping("/specialties")
    public List<SpecialtyDto> getSpecialties() {
        return publicWebsiteService.getSpecialties();
    }

    @PostMapping("/demo-email/send")
    @CrossOrigin(origins = "https://realestate.al/")
    public ResponseEntity<String> sendDemoRequest(@RequestBody EmailRequest request) {
        try {
            emailService.sendDemoRequest(request.getAgency(), request.getEmail(), request.getSize());
            return ResponseEntity.ok("Sent");
        } catch (Exception e) {
            log.error("Error in sendDemoRequest for agency={}: {}", request.getAgency(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to send email: " + e.getMessage());
        }
    }

    @PostMapping(value = "/ticket/send")
    @CrossOrigin(origins = "https://realestate.al/")
    public ResponseEntity<String> sendTicket(@ModelAttribute TicketRequest request) {
        try {
            String ticketId = "IMR-" + (System.currentTimeMillis() % 100000);
            emailService.sendTicketConfirmation(request.getEmail(), ticketId, request.getCategory());
            emailService.sendTicketNotification(ticketId, request.getEmail(), request.getSubject(),
                    request.getCategory(), request.getDescription(), request.getAttachment());
            return ResponseEntity.ok(ticketId);
        } catch (Exception e) {
            log.error("Error in sendTicket for email={}: {}", request.getEmail(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to send ticket: " + e.getMessage());
        }
    }

    @PostMapping("/inquiry")
    public ResponseEntity<Void> inquiry(
            @RequestParam Long agencyId,
            @RequestBody PropertyInquiryRequest req) {
        try {
            publicWebsiteService.submitPropertyInquiry(agencyId, req);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in inquiry for agencyId={}: {}", agencyId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/contact")
    public ResponseEntity<Void> contact(
            @RequestParam Long agencyId,
            @RequestBody ContactRequest req) {
        try {
            publicWebsiteService.sendContactEmail(agencyId, req);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in contact for agencyId={}: {}", agencyId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/careers")
    public ResponseEntity<Void> careers(
            @RequestParam Long agencyId,
            @RequestBody CareerRequest req) {
        try {
            publicWebsiteService.sendCareerEmail(agencyId, req);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in careers for agencyId={}: {}", agencyId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}