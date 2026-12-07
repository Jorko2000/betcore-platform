package com.betcore.sportsbook.api;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.view.RedirectView;

/** Friendly landing route so opening the service root takes the user to its API documentation. */
@Controller
public class ServiceHomeController {
    @GetMapping("/")
    public RedirectView home() {
        return new RedirectView("/swagger-ui.html");
    }
}
