package com.university.accountstracker.controller;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * This controller handles requests for general pages that don't require
 * complex data loading, like the new OneCard promotional page.
 */
@Controller
public class OneCardController {

    /**
     * Responds to requests for the /onecard URL and returns the onecard.html template.
     * This is the endpoint that makes the new page accessible to users.
     *
     * @return The name of the Thymeleaf template to render ("onecard").
     */
    @GetMapping("/onecard")
    public String showOneCardPage() {
        // This tells Spring Boot to find and render "onecard.html" from your templates directory.
        return "onecard";
    }
}
