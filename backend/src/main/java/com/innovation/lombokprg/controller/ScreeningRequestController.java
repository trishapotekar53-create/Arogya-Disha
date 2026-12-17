package com.innovation.lombokprg.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import com.innovation.lombokprg.model.ScreeningRequest;
import com.innovation.lombokprg.service.ScreeningRequestService;

@RestController
@RequestMapping("/api/screening-requests")
@CrossOrigin(origins = {
        "http://localhost:3000",
        "http://localhost:3001"
})
public class ScreeningRequestController {

    @Autowired
    private ScreeningRequestService screeningRequestService;

    // CITIZEN - CREATE SCREENING REQUEST
    @PostMapping
    public ScreeningRequest createRequest() {
        return screeningRequestService.createRequest();
    }

    // CITIZEN - MY REQUESTS
    @GetMapping("/my")
    public List<ScreeningRequest> myRequests() {
        return screeningRequestService.myRequests();
    }

    // ASHA - PENDING REQUESTS
    @GetMapping("/pending")
    public List<ScreeningRequest> pendingRequests() {
        return screeningRequestService.pendingRequests();
    }

    // ASHA - ACCEPT REQUEST
    @PostMapping("/{id}/accept")
    public ScreeningRequest acceptRequest(@PathVariable Long id) {
        return screeningRequestService.acceptRequest(id);
    }

    // ASHA - START SCREENING
    @PostMapping("/{id}/start")
    public ScreeningRequest startScreening(@PathVariable Long id) {
        return screeningRequestService.startScreening(id);
    }

    // ASHA - ASSIGNED REQUESTS
    @GetMapping("/assigned")
    public List<ScreeningRequest> assignedRequests() {
        return screeningRequestService.assignedRequests();
    }

    // ASHA - COMPLETE SCREENING
    @PostMapping("/{id}/complete")
    public ScreeningRequest completeScreening(@PathVariable Long id) {
        return screeningRequestService.completeScreening(id);
    }

    // ASHA - CANCEL A COMPLETED SCREENING REQUEST
    @PostMapping("/{id}/cancel")
    public ScreeningRequest cancelCompletedRequest(@PathVariable Long id) {
        return screeningRequestService.cancelCompletedRequest(id);
    }
}