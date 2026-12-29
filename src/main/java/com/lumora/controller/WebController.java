package com.lumora.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Optional standalone build: deep links resolve to the Angular application. */
@Controller
public class WebController {
    @GetMapping({
        "/login",
        "/dashboard",
        "/reports",
        "/lumus",
        "/targets",
        "/sales",
        "/products",
        "/inventory",
        "/movements",
        "/stores",
        "/suppliers",
        "/companies",
        "/departments",
        "/roles",
        "/users"
    })
    public String angular() {
        return "forward:/index.html";
    }
}
