package edu.t43.service;

import edu.t43.common.Input;
import edu.t43.common.PageResult;
import edu.t43.dto.ReturnQuery;
import edu.t43.dto.ReviewQuery;
import edu.t43.entity.ReturnRecord;
import edu.t43.entity.ReviewRecord;
import edu.t43.entity.StorageTransfer;
import edu.t43.exception.BusinessException;
import edu.t43.mapper.ClaimMapper;
import edu.t43.mapper.ItemMapper;
import edu.t43.mapper.ReviewMapper;
import edu.t43.vo.DecisionVO;
import edu.t43.vo.ReturnReceiptVO;
import edu.t43.vo.ReviewDetailVO;
import edu.t43.vo.ReviewSummaryVO;
import edu.t43.vo.StatisticsVO;
import edu.t43.vo.StatusCountVO;
import edu.t43.vo.TransferReceiptVO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 处理审核、交接、归还和统计业务，由 Spring 管理并注入 Controller。
@Service
public class ReviewService {
    // 通过 mapper 操作审核和归还记录，通过 claims 操作认领申请，通过 items 操作物品。
    private final ReviewMapper mapper;
    private final ClaimMapper claims;
    private final ItemMapper items;

    // 通过构造器注入 ReviewMapper、ClaimMapper 和 ItemMapper 的代理对象。
    public ReviewService(ReviewMapper mapper, ClaimMapper claims, ItemMapper items) {
        this.mapper = mapper;
        this.claims = claims;
        this.items = items;
    }

    // 分页查询待审核申请或审核历史。在同一事务中查询本页记录和总数，实际读库由数据源路由配置决定。
    @Transactional//防止查询审核列表时，走从库，导致查询结果不一致
    public PageResult<ReviewSummaryVO> list(String tab, int page, int size) {
        // 校验审核分类，仅接受 pending 和 history，其他值返回 400。
        if (!"pending".equals(tab) && !"history".equals(tab)) throw new BusinessException(400, "审核分类不正确");
        // 计算分页偏移量。每页 10 条时，第 2 页跳过前 10 条。
        ReviewQuery query = new ReviewQuery(page, size);
        query.tab = tab;
        // 调用 reviews 查询本页记录，调用 countReviews 统计总数，合并为 PageResult。
        return new PageResult<>(mapper.reviews(query), mapper.countReviews(query), query);
    }

    // 查询审核详情并补充认领凭证，申请不存在时返回 404。
    @Transactional//防止查询审核详情时，走从库，导致查询结果不一致
    public ReviewDetailVO detail(long id) {
        ReviewDetailVO claim = Input.exists(mapper.detail(Input.id(id)));
        // 查询同一申请下的多条补充凭证，填入 claim.proofs。
        claim.proofs = claims.proofs(id);
        return claim;
    }

    // 通过或驳回认领申请。在同一事务中更新申请和物品状态，保存审核记录及两条状态日志。
    @Transactional
    public DecisionVO decide(long id, long reviewer, boolean approved, String comment) {
        // 校验申请编号，查询该申请对应的物品编号 itemId。
        long item = Input.exists(claims.claim(Input.id(id))).itemId;
        // 根据审核结果计算新状态。通过时申请 0→1、物品 2→3。驳回时申请 0→2、物品 2→1。
        int decision = approved ? 1 : 2;
        int itemStatus = approved ? 3 : 1;
        // 去掉审核意见首尾空白。通过时可不填，驳回时至少填写 1 个字符，最多 500 个字符。
        String opinion = Input.text(comment, "审核意见", approved ? 0 : 1, 500);
        // 更新待审核申请。仅当旧状态为 0 时修改，影响行数不等于 1 时抛出 409 业务异常。
        Input.changed(claims.changeClaim(id, 0, decision));
        // 更新核验中的物品。若状态已改变，校验失败会使本次事务回滚。
        Input.changed(items.changeItem(item, 2, itemStatus));
        // 组装审核记录，将登录审核员的编号存入 operatorId，对应审核表的 reviewer_id。
        ReviewRecord review = new ReviewRecord();
        review.claimId = id;
        review.operatorId = reviewer;
        review.decision = decision;
        review.comment = opinion;
        // 保存审核决定和意见，关联当前申请与审核员。
        mapper.insertReview(review);
        String action = approved ? "审核通过" : "审核驳回";
        // 分别记录认领申请和物品的状态变化，使用各自的编号和状态值。
        claims.logClaim(id, reviewer, 0, decision, action);
        mapper.logItem(item, reviewer, 2, itemStatus, action);
        // 返回申请编号、申请新状态和物品新状态，由 Controller 封装响应。
        return new DecisionVO(id, decision, itemStatus);
    }

    // 登记物品交接。在同一事务中更新保管点并保存交接历史，物品状态保持不变。
    @Transactional
    public TransferReceiptVO transfer(long item, long keeper, Long fromStorage, Long toStorage, String remark) {
        Input.id(item);
        long from = Input.id(fromStorage);
        long to = Input.id(toStorage);
        // 校验保管点编号，拒绝同一地点之间的交接，并检查目标保管点是否存在。
        if (from == to || items.countLocation(to) == 0) throw new BusinessException(400, "请选择不同的有效保管点");
        String note = Input.text(remark, "交接备注", 0, 300);
        // 核对原保管点和物品状态。物品已归还或已被移走时，更新失败并返回 409。
        Input.changed(items.moveItem(item, from, to));
        StorageTransfer transfer = new StorageTransfer();
        transfer.itemId = item;
        transfer.operatorId = keeper;
        transfer.fromId = from;
        transfer.toId = to;
        transfer.remark = note;
        // 保存交接记录，使用数据库回填的 transfer.id 生成交接回执。
        mapper.insertTransfer(transfer);
        return new TransferReceiptVO(transfer.id);
    }

    // 分页查询待归还物品或已归还物品。claimId 为空时不按申请编号筛选。
    @Transactional//防止查询归还列表时，走从库，导致查询结果不一致，获取最新归还状态
    public PageResult<?> returnList(Long claimId, int page, int size, boolean pending) {
        if (claimId != null) Input.id(claimId);
        ReturnQuery query = new ReturnQuery(page, size);
        query.claimId = claimId;
        // pending 为 true 时查询审核通过且待归还的物品，为 false 时查询归还记录。两种查询都返回本页数据和总数。
        if (pending) return new PageResult<>(mapper.pending(query), mapper.countPending(query), query);
        return new PageResult<>(mapper.returns(query), mapper.countReturns(query), query);
    }

    // 确认物品归还并生成回执。在同一事务中更新申请和物品状态，保存归还记录及两条日志。
    @Transactional
    public ReturnReceiptVO confirm(long keeper, Long claimId, Long storage, String remark) {
        long id = Input.id(claimId);
        long location = Input.id(storage);
        // 根据申请查找对应的物品，避免物品编号与申请不匹配。归还备注最多 300 个字符。
        long item = Input.exists(claims.claim(id)).itemId;
        String note = Input.text(remark, "归还备注", 0, 300);
        // 将审核通过的申请从 1 改为 4，防止重复确认领取。
        Input.changed(claims.changeClaim(id, 1, 4));
        // 核对物品状态和保管点。物品必须处于待归还状态 3，校验失败时一并回滚申请状态。
        Input.changed(items.returnItem(item, location));
        ReturnRecord returned = new ReturnRecord();
        returned.claimId = id;
        returned.itemId = item;
        returned.operatorId = keeper;
        returned.storageId = location;
        returned.remark = note;
        // 插入归还记录，将新主键回填到 returned.id，再写入申请和物品状态日志。
        mapper.insertReturn(returned);
        claims.logClaim(id, keeper, 1, 4, "已领取");
        mapper.logItem(item, keeper, 3, 4, "确认归还");
        // 按归还记录编号查询回执，读取数据库保存的归还时间 created_at。
        return mapper.returnDetail(returned.id);
    }

    // 统计各状态物品数量并计算认领成功率。查询一次物品分组，再分别查询已领取和已驳回的申请数。
    public StatisticsVO statistics() {
        // 按物品状态 0 至 4 初始化计数，数据库未返回的状态保持为 0。
        long[] counts = new long[5];
        for (StatusCountVO row : mapper.itemCounts()) {
            counts[row.status] = row.total;
        }
        List<StatusCountVO> breakdown = new ArrayList<>();
        long total = 0;
        // 汇总五种状态的物品数量，生成完整的状态分布和物品总数。
        for (int i = 0; i < counts.length; i++) {
            total += counts[i];
            breakdown.add(new StatusCountVO(i, counts[i]));
        }
        // 统计已领取和已驳回的申请。未领取、已撤回和待审核的申请不计入成功率分母。
        long returned = mapper.countClaims(4);
        long rejected = mapper.countClaims(2);
        long finished = returned + rejected;
        BigDecimal rate = null;
        // 计算认领成功率。已领取数 × 100 ÷（已领取数 + 已驳回数），四舍五入保留两位小数，分母为 0 时返回 null。
        if (finished > 0) rate = BigDecimal.valueOf(returned * 100).divide(BigDecimal.valueOf(finished), 2, RoundingMode.HALF_UP);
        StatisticsVO result = new StatisticsVO();
        result.itemTotal = total;
        result.itemCounts = breakdown;
        result.returned = returned;
        result.rejected = rejected;
        result.finished = finished;
        result.successRate = rate;
        return result;
    }
}
