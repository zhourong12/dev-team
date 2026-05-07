package com.screencontract.api;

import com.screencontract.api.dto.*;
import com.screencontract.service.FamilyService;
import com.screencontract.service.HistoryService;
import com.screencontract.service.SummaryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/families")
public class FamilyController {

    private final FamilyService familyService;
    private final SummaryService summaryService;
    private final HistoryService historyService;

    public FamilyController(FamilyService familyService, SummaryService summaryService, HistoryService historyService) {
        this.familyService = familyService;
        this.summaryService = summaryService;
        this.historyService = historyService;
    }

    @PostMapping
    public CreateFamilyResponse create(@Valid @RequestBody CreateFamilyRequest req) {
        return familyService.createFamily(req);
    }

    @PostMapping("/join")
    public JoinFamilyResponse join(@Valid @RequestBody JoinFamilyRequest req) {
        return familyService.join(req);
    }

    @GetMapping("/{familyId}/contract")
    public ContractResponse contract(@PathVariable long familyId) {
        return familyService.getContract(familyId, SecurityUtils.principal().memberId());
    }

    @PutMapping("/{familyId}/contract")
    public ContractResponse updateContract(@PathVariable long familyId, @Valid @RequestBody UpdateContractRequest req) {
        return familyService.updateContract(familyId, SecurityUtils.principal().memberId(), req);
    }

    @GetMapping("/{familyId}/summary/today")
    public TodaySummaryResponse summary(@PathVariable long familyId) {
        return summaryService.today(SecurityUtils.principal().memberId(), familyId);
    }

    @GetMapping("/{familyId}/history/daily")
    public List<DailyHistoryItem> dailyHistory(
            @PathVariable long familyId, @RequestParam(name = "days", defaultValue = "14") int days) {
        return historyService.dailyHistory(SecurityUtils.principal().memberId(), familyId, days);
    }

    @GetMapping("/{familyId}/history/contract")
    public List<ContractHistoryItem> contractHistory(
            @PathVariable long familyId, @RequestParam(name = "limit", defaultValue = "30") int limit) {
        return historyService.contractHistory(SecurityUtils.principal().memberId(), familyId, limit);
    }
}
