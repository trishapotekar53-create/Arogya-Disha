package com.innovation.lombokprg.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.innovation.lombokprg.model.Referral;
import com.innovation.lombokprg.service.ReferralService;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:5173")
public class ReferralController {

    @Autowired
    private ReferralService referralService;

    @PostMapping("/referrals")
    public Referral insert(@RequestBody Referral referral) {

        return referralService.insert(referral);

    }

    @GetMapping("/referrals")
    public List<Referral> getAll() {

        return referralService.getAll();

    }

    @GetMapping("/referrals/{id}")
    public Referral search(@PathVariable Long id) {

        return referralService.search(id);

    }

    @PutMapping("/referrals/{id}")
    public Referral update(@PathVariable Long id,
                           @RequestBody Referral referral) {

        referral.setId(id);

        return referralService.update(referral);

    }

    @DeleteMapping("/referrals/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        referralService.delete(id);

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);

    }

}