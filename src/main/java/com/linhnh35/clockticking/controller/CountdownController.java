package com.linhnh35.clockticking.controller;

import com.linhnh35.clockticking.dto.CountdownResponse;
import com.linhnh35.clockticking.dto.CreateCountdownRequest;
import com.linhnh35.clockticking.dto.UpdateCountdownRequest;
import com.linhnh35.clockticking.service.CountdownService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/countdowns")
@CrossOrigin(origins = "*")
public class CountdownController {

    private final CountdownService countdownService;

    public CountdownController(CountdownService countdownService) {
        this.countdownService = countdownService;
    }

    @GetMapping
    public List<CountdownResponse> listMine() {
        var ownerEmail = resolveOwnerEmail();
        if (ownerEmail == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return countdownService.listByOwner(ownerEmail);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CountdownResponse create(@RequestBody CreateCountdownRequest request) {
        return countdownService.create(request, resolveOwnerEmail());
    }

    @GetMapping("/{slug}")
    public CountdownResponse get(@PathVariable String slug) {
        return countdownService.getBySlug(slug);
    }

    @GetMapping("/{slug}/edit")
    public CountdownResponse getForEdit(@PathVariable String slug,
                                        @RequestParam(required = false) String token) {
        return countdownService.getForEdit(slug, token, resolveOwnerEmail());
    }

    @PutMapping("/{slug}")
    public CountdownResponse update(@PathVariable String slug, @RequestBody UpdateCountdownRequest request) {
        return countdownService.update(slug, request, resolveOwnerEmail());
    }

    @DeleteMapping("/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String slug,
                       @RequestParam(required = false) String editToken) {
        countdownService.delete(slug, editToken, resolveOwnerEmail());
    }

    private String resolveOwnerEmail() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return auth.getName();
    }
}
