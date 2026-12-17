package com.cetvocab.backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cetvocab.backend.model.ExpeditionBlueprintDto;
import com.cetvocab.backend.model.ExpeditionRunRequest;
import com.cetvocab.backend.model.ExpeditionSummaryDto;
import com.cetvocab.backend.security.CurrentUser;
import com.cetvocab.backend.service.ExpeditionService;

@RestController
@RequestMapping("/api/expedition")
public class ExpeditionController {

    private final ExpeditionService expeditionService;

    public ExpeditionController(ExpeditionService expeditionService) {
        this.expeditionService = expeditionService;
    }

    @GetMapping("/blueprint")
    public ExpeditionBlueprintDto blueprint() {
        return expeditionService.blueprint(CurrentUser.id());
    }

    @GetMapping("/summary")
    public ExpeditionSummaryDto summary() {
        return expeditionService.summary(CurrentUser.id());
    }

    @PostMapping("/runs")
    public ExpeditionSummaryDto submitRun(@RequestBody ExpeditionRunRequest request) {
        return expeditionService.submitRun(CurrentUser.id(), request);
    }
}
