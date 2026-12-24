package edu.t43.controller;

import edu.t43.common.PageResult;
import edu.t43.common.Result;
import edu.t43.dto.ReturnForm;
import edu.t43.dto.ReviewForm;
import edu.t43.dto.TransferForm;
import edu.t43.exception.BusinessException;
import edu.t43.security.Auth;
import edu.t43.service.ReviewService;
import edu.t43.vo.DecisionVO;
import edu.t43.vo.ReturnReceiptVO;
import edu.t43.vo.ReviewDetailVO;
import edu.t43.vo.ReviewSummaryVO;
import edu.t43.vo.StatisticsVO;
import edu.t43.vo.TransferReceiptVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

// 处理审核、交接、归还和统计请求。类上的 /api 与方法路径共同组成接口地址。
@RestController
@RequestMapping("/api")
public class ReviewController {
    // 通过构造器注入 ReviewService，交给它执行具体业务。
    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    // 查询待审核申请或审核历史。GET /api/reviews 默认返回第 1 页的 10 条待审核申请。
    @GetMapping("/reviews")
    public Result<PageResult<ReviewSummaryVO>> list(@RequestParam(defaultValue = "pending") String tab, @RequestParam(defaultValue = "1") int pageNum,
                                                    @RequestParam(defaultValue = "10") int pageSize, HttpServletRequest request) {
        // 校验审核员权限。列表包含符合条件的所有申请，不按当前审核员筛选。
        Auth.require(request, Auth.REVIEWER);
        // 调用 ReviewService.list 查询本页记录和总数，用 Result.ok 封装分页结果。
        return Result.ok(service.list(tab, pageNum, pageSize));
    }

    // 查询认领申请详情。GET /api/reviews/{id} 按申请编号返回申请信息和补充凭证。
    @GetMapping("/reviews/{id}")
    public Result<ReviewDetailVO> detail(@PathVariable long id, HttpServletRequest request) {
        Auth.require(request, Auth.REVIEWER);
        return Result.ok(service.detail(id));
    }

    // 通过认领申请。POST /api/reviews/{id}/approve 从登录信息获取审核员编号，审核意见可省略。
    @PostMapping("/reviews/{id}/approve")
    public Result<DecisionVO> approve(@PathVariable long id, @RequestBody(required = false) ReviewForm form, HttpServletRequest request) {
        // 向 decide 传入 true 表示通过。请求体为空时将审核意见设为 null。
        return Result.ok(service.decide(id, Auth.require(request, Auth.REVIEWER), true, form == null ? null : form.comment));
    }

    // 驳回认领申请。POST /api/reviews/{id}/reject 需要提交审核意见，由业务层校验内容。
    @PostMapping("/reviews/{id}/reject")
    public Result<DecisionVO> reject(@PathVariable long id, @RequestBody ReviewForm form, HttpServletRequest request) {
        // 向 decide 传入 false 表示驳回。申请状态从 0 变为 2，物品状态从 2 恢复为 1。
        return Result.ok(service.decide(id, Auth.require(request, Auth.REVIEWER), false, form.comment));
    }

    // 登记物品交接。POST /api/items/{id}/transfers 使用物品编号，历史记录由 ItemController.detail 查询。
    @PostMapping("/items/{id}/transfers")
    public Result<TransferReceiptVO> transfer(@PathVariable long id, @jakarta.validation.Valid @RequestBody TransferForm form, HttpServletRequest request) {
        // 校验原保管点和目标保管点编号，用当前登录的保管员作为经办人。
        return Result.ok(service.transfer(id, Auth.require(request, Auth.KEEPER), form.fromStorageId, form.toStorageId, form.remark));
    }

    // 查询待归还物品。保管员可在 GET /api/returns/pending 中传入 claimId 筛选指定申请。
    @GetMapping("/returns/pending")
    public Result<PageResult<?>> pending(@RequestParam(required = false) Long claimId, @RequestParam(defaultValue = "1") int pageNum,
                                         @RequestParam(defaultValue = "10") int pageSize, HttpServletRequest request) {
        Auth.require(request, Auth.KEEPER);
        // 传入 true，调用 pending 和 countPending 查询待归还物品及总数。
        return Result.ok(service.returnList(claimId, pageNum, pageSize, true));
    }

    // 确认物品归还。POST /api/returns 接收申请编号、实际保管点编号和可选备注。
    @PostMapping("/returns")
    public Result<ReturnReceiptVO> confirm(@jakarta.validation.Valid @RequestBody ReturnForm form, HttpServletRequest request) {
        // 从登录信息取得保管员编号，根据申请查找物品，返回归还编号和时间。
        return Result.ok(service.confirm(Auth.require(request, Auth.KEEPER), form.claimId, form.storageId, form.remark));
    }

    // 查询已归还物品。GET /api/returns 按页返回归还历史，可按申请编号筛选。
    @GetMapping("/returns")
    public Result<PageResult<?>> returns(@RequestParam(required = false) Long claimId, @RequestParam(defaultValue = "1") int pageNum,
                                         @RequestParam(defaultValue = "10") int pageSize, HttpServletRequest request) {
        Auth.require(request, Auth.KEEPER);
        // 传入 false，调用 returns 和 countReturns 查询已归还物品及总数。
        return Result.ok(service.returnList(claimId, pageNum, pageSize, false));
    }

    // 查询物品状态分布和认领成功率。GET /api/statistics 要求登录，学生无权访问。
    @GetMapping("/statistics")
    public Result<StatisticsVO> statistics(HttpServletRequest request) {
        if (Auth.role(request) == Auth.STUDENT) throw new BusinessException(403, "当前角色没有操作权限");
        // 由 ReviewService.statistics 汇总各状态数量，补齐零值并计算成功率。
        return Result.ok(service.statistics());
    }
}
