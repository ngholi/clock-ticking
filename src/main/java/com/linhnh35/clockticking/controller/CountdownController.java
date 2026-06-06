package com.linhnh35.clockticking.controller;

import com.linhnh35.clockticking.dto.CountdownResponse;
import com.linhnh35.clockticking.dto.CreateCountdownRequest;
import com.linhnh35.clockticking.dto.UpdateCountdownRequest;
import com.linhnh35.clockticking.service.CountdownService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/countdowns")
@CrossOrigin(origins = "*")
public class CountdownController {

    private final CountdownService countdownService;

    public CountdownController(CountdownService countdownService) {
        this.countdownService = countdownService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CountdownResponse create(@RequestBody CreateCountdownRequest request) {
        return countdownService.create(request);
    }

    @GetMapping("/{slug}")
    public CountdownResponse get(@PathVariable String slug) {
        return countdownService.getBySlug(slug);
    }

    @GetMapping("/{slug}/edit")
    public CountdownResponse getForEdit(@PathVariable String slug, @RequestParam String token) {
        return countdownService.getForEdit(slug, token);
    }

    @PutMapping("/{slug}")
    public CountdownResponse update(@PathVariable String slug, @RequestBody UpdateCountdownRequest request) {
        return countdownService.update(slug, request);
    }

    @DeleteMapping("/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String slug, @RequestParam String editToken) {
        countdownService.delete(slug, editToken);
    }
}
