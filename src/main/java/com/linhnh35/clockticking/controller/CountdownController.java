package com.linhnh35.clockticking.controller;

import com.linhnh35.clockticking.model.Countdown;
import com.linhnh35.clockticking.repository.CountdownRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/countdowns")
@CrossOrigin(origins = "*") // For development convenience
public class CountdownController {

    private final CountdownRepository repository;

    public CountdownController(CountdownRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Countdown> getAll() {
        return repository.findAll();
    }

    @PostMapping
    public Countdown create(@RequestBody Countdown countdown) {
        return repository.save(countdown);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        repository.deleteById(id);
    }
}
