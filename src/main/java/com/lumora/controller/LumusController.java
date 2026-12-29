package com.lumora.controller;

import com.lumora.dto.LumusDTO.*;
import com.lumora.service.LumusService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/lumus")
public class LumusController {
    private final LumusService lumus;
    public LumusController(LumusService lumus) { this.lumus = lumus; }
    @GetMapping public Overview overview() { return lumus.overview(); }
    @PutMapping("/profile") public Profile save(@Valid @RequestBody Profile profile) { return lumus.save(profile); }
    @PostMapping("/ask") public Answer ask(@Valid @RequestBody Question question) { return lumus.ask(question); }
}
