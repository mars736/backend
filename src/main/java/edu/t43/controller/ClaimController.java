package edu.t43.controller;

import edu.t43.common.PageResult;
import edu.t43.common.Result;
import edu.t43.dto.ClaimForm;
import edu.t43.dto.LoginForm;
import edu.t43.dto.ProofForm;
import edu.t43.dto.RegisterForm;
import edu.t43.security.Auth;
import edu.t43.service.ClaimService;
import edu.t43.vo.ClaimDetailVO;
import edu.t43.vo.ClaimLogVO;
import edu.t43.vo.ClaimStatusVO;
import edu.t43.vo.ClaimSummaryVO;
import edu.t43.vo.LoginVO;
import edu.t43.vo.ProofReceiptVO;
import edu.t43.vo.RegisterVO;
import edu.t43.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import edu.t43.exception.BusinessException;

@RestController
@RequestMapping("/api")
public class ClaimController {
    private final ClaimService claims;

    public ClaimController(ClaimService claims) {
        this.claims = claims;
    }

    @PostMapping("/auth/register")
    public Result<RegisterVO> register(@RequestBody RegisterForm form) {
        return Result.ok(claims.register(form));
    }

    @PostMapping("/auth/login")
    public Result<LoginVO> login(@RequestBody LoginForm form) {
        return Result.ok(claims.login(form));
    }

    @GetMapping("/auth/me")
    public Result<UserVO> me(HttpServletRequest request) {
        return Result.ok(claims.me(Auth.user(request)));
    }

    @PostMapping("/claims")
    public Result<ClaimStatusVO> submit(@jakarta.validation.Valid @RequestBody ClaimForm form, HttpServletRequest request) {
        return Result.ok(claims.submit(Auth.require(request, Auth.STUDENT), form.itemId, form.claimReason));
    }

    @GetMapping("/claims/mine")
    public Result<PageResult<ClaimSummaryVO>> mine(@RequestParam(required = false) Integer status, @RequestParam(defaultValue = "1") int pageNum,
                                                   @RequestParam(defaultValue = "10") int pageSize, HttpServletRequest request) {
        return Result.ok(claims.mine(Auth.require(request, Auth.STUDENT), status, pageNum, pageSize));
    }

    @GetMapping("/claims/{id}")
    public Result<ClaimDetailVO> detail(@PathVariable long id, HttpServletRequest request) {
        return Result.ok(claims.detail(id, Auth.require(request, Auth.STUDENT)));
    }

    @PostMapping("/claims/{id}/proofs")
    public Result<ProofReceiptVO> proof(@PathVariable long id, @RequestBody ProofForm form, HttpServletRequest request) {
        return Result.ok(claims.proof(id, Auth.require(request, Auth.STUDENT), form.content));
    }

    @PostMapping("/claims/{id}/withdraw")
    public Result<ClaimStatusVO> withdraw(@PathVariable long id, HttpServletRequest request) {
        return Result.ok(claims.withdraw(id, Auth.require(request, Auth.STUDENT)));
    }

    @GetMapping("/claims/{id}/logs")
    public Result<List<ClaimLogVO>> logs(@PathVariable long id, HttpServletRequest request) {
        return Result.ok(claims.logs(id, Auth.require(request, Auth.STUDENT)));
    }
}
