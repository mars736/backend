package edu.t43.controller;

import edu.t43.common.Result;
import edu.t43.dto.ReturnForm;
import edu.t43.dto.TransferForm;
import edu.t43.exception.BusinessException;
import edu.t43.security.Auth;
import edu.t43.service.ReviewService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReviewController {
    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @GetMapping("/reviews")
    public Result<?> list(@RequestParam(defaultValue = "pending") String tab, @RequestParam(defaultValue = "1") int pageNum,
                          @RequestParam(defaultValue = "10") int pageSize, HttpServletRequest request) {
        Auth.require(request, Auth.REVIEWER);
        return Result.ok(service.list(tab, pageNum, pageSize));
    }

    @GetMapping("/reviews/{id}")
    public Result<?> detail(@PathVariable long id, HttpServletRequest request) {
        Auth.require(request, Auth.REVIEWER);
        return Result.ok(service.detail(id));
    }

    @PostMapping("/reviews/{id}/approve")
    public Result<?> approve(@PathVariable long id, @RequestBody(required = false) Map<String, String> form, HttpServletRequest request) {
        return Result.ok(service.decide(id, Auth.require(request, Auth.REVIEWER), true, form == null ? null : form.get("comment")));
    }

    @PostMapping("/reviews/{id}/reject")
    public Result<?> reject(@PathVariable long id, @RequestBody Map<String, String> form, HttpServletRequest request) {
        return Result.ok(service.decide(id, Auth.require(request, Auth.REVIEWER), false, form.get("comment")));
    }

    @PostMapping("/items/{id}/transfers")
    public Result<?> transfer(@PathVariable long id, @jakarta.validation.Valid @RequestBody TransferForm form, HttpServletRequest request) {
        return Result.ok(service.transfer(id, Auth.require(request, Auth.KEEPER), form.fromStorageId, form.toStorageId, form.remark));
    }

    @GetMapping("/returns/pending")
    public Result<?> pending(@RequestParam(required = false) Long claimId, @RequestParam(defaultValue = "1") int pageNum,
                             @RequestParam(defaultValue = "10") int pageSize, HttpServletRequest request) {
        Auth.require(request, Auth.KEEPER);
        return Result.ok(service.returnList(claimId, pageNum, pageSize, true));
    }

    @PostMapping("/returns")
    public Result<?> confirm(@jakarta.validation.Valid @RequestBody ReturnForm form, HttpServletRequest request) {
        return Result.ok(service.confirm(Auth.require(request, Auth.KEEPER), form.claimId, form.storageId, form.remark));
    }

    @GetMapping("/returns")
    public Result<?> returns(@RequestParam(required = false) Long claimId, @RequestParam(defaultValue = "1") int pageNum,
                             @RequestParam(defaultValue = "10") int pageSize, HttpServletRequest request) {
        Auth.require(request, Auth.KEEPER);
        return Result.ok(service.returnList(claimId, pageNum, pageSize, false));
    }

    @GetMapping("/statistics")
    public Result<?> statistics(HttpServletRequest request) {
        if (Auth.role(request) == Auth.STUDENT) throw new BusinessException(403, "当前角色没有操作权限");
        return Result.ok(service.statistics());
    }
}
