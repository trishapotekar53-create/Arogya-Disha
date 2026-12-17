package com.innovation.lombokprg.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.innovation.lombokprg.service.AnalyticsService;
import com.innovation.lombokprg.service.CurrentUserService;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    @Autowired
    private AnalyticsService analyticsService;

    @Autowired
    private CurrentUserService currentUserService;


    /*
     * Existing admin analytics.
     */
    @GetMapping("/summary")
    public Map<String, Object> summary() {

        return analyticsService.summary(
                currentUserService.requireUser()
        );
    }


    /*
     * PHC Review Dashboard.
     *
     * In the current prototype ADMIN acts as the
     * facility/PHC reviewer.
     */
    @GetMapping("/phc")
    public Map<String, Object> phcDashboard() {

        return analyticsService.phcDashboard(
                currentUserService.requireUser()
        );
    }
}