package edu.t43.service;

import edu.t43.common.Input;
import edu.t43.exception.BusinessException;
import edu.t43.mapper.ClaimMapper;
import edu.t43.mapper.ItemMapper;
import edu.t43.mapper.ReviewMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ReviewService {
    private final ReviewMapper mapper;
    private final ClaimMapper claims;
    private final ItemMapper items;

    public ReviewService(ReviewMapper mapper, ClaimMapper claims, ItemMapper items) {
        this.mapper = mapper;
        this.claims = claims;
        this.items = items;
    }

    public Map<String, Object> list(String tab, int page, int size) {
        if (!"pending".equals(tab) && !"history".equals(tab)) throw new BusinessException(400, "审核分类不正确");
        Map<String, Object> query = Input.filters(page, size);
        query.put("tab", tab);
        return Input.page(mapper.reviews(query), mapper.countReviews(query), query);
    }

    public Map<String, Object> detail(long id) {
        Map<String, Object> claim = Input.exists(mapper.detail(Input.id(id)));
        claim.put("proofs", claims.proofs(id));
        return claim;
    }

    @Transactional
    public Map<String, Object> decide(long id, long reviewer, boolean approved, String comment) {
        long item = Input.number(Input.exists(claims.claim(Input.id(id))), "itemId");
        int decision = approved ? 1 : 2;
        int itemStatus = approved ? 3 : 1;
        String opinion = Input.text(comment, "审核意见", approved ? 0 : 1, 500);
        Input.changed(claims.changeClaim(id, 0, decision));
        Input.changed(items.changeItem(item, 2, itemStatus));
        mapper.insertReview(Input.values("claimId", id, "operatorId", reviewer, "decision", decision, "comment", opinion));
        String action = approved ? "审核通过" : "审核驳回";
        claims.logClaim(id, reviewer, 0, decision, action);
        mapper.logItem(item, reviewer, 2, itemStatus, action);
        return Input.values("claimId", id, "status", decision, "itemStatus", itemStatus);
    }

    @Transactional
    public Map<String, Object> transfer(long item, long keeper, Long fromStorage, Long toStorage, String remark) {
        Input.id(item);
        long from = Input.id(fromStorage);
        long to = Input.id(toStorage);
        if (from == to || items.countLocation(to) == 0) throw new BusinessException(400, "请选择不同的有效保管点");
        String note = Input.text(remark, "交接备注", 0, 300);
        Input.changed(items.moveItem(item, from, to));
        Map<String, Object> transfer = Input.values("itemId", item, "operatorId", keeper, "fromId", from, "toId", to, "remark", note);
        mapper.insertTransfer(transfer);
        return Input.values("transferId", transfer.get("id"));
    }

    public Map<String, Object> returnList(Long claimId, int page, int size, boolean pending) {
        if (claimId != null) Input.id(claimId);
        Map<String, Object> query = Input.filters(page, size);
        query.put("claimId", claimId);
        if (pending) return Input.page(mapper.pending(query), mapper.countPending(query), query);
        return Input.page(mapper.returns(query), mapper.countReturns(query), query);
    }

    @Transactional
    public Map<String, Object> confirm(long keeper, Long claimId, Long storage, String remark) {
        long id = Input.id(claimId);
        long location = Input.id(storage);
        long item = Input.number(Input.exists(claims.claim(id)), "itemId");
        String note = Input.text(remark, "归还备注", 0, 300);
        Input.changed(claims.changeClaim(id, 1, 4));
        Input.changed(items.returnItem(item, location));
        Map<String, Object> returned = Input.values("claimId", id, "itemId", item, "operatorId", keeper, "storageId", location, "remark", note);
        mapper.insertReturn(returned);
        claims.logClaim(id, keeper, 1, 4, "已领取");
        mapper.logItem(item, keeper, 3, 4, "确认归还");
        return mapper.returnDetail(Input.number(returned, "id"));
    }

    public Map<String, Object> statistics() {
        long[] counts = new long[5];
        for (Map<String, Object> row : mapper.itemCounts()) {
            counts[(int) Input.number(row, "status")] = Input.number(row, "total");
        }
        List<Map<String, Object>> breakdown = new ArrayList<>();
        long total = 0;
        for (int i = 0; i < counts.length; i++) {
            total += counts[i];
            breakdown.add(Input.values("status", i, "total", counts[i]));
        }
        long returned = mapper.countClaims(4);
        long rejected = mapper.countClaims(2);
        long finished = returned + rejected;
        BigDecimal rate = null;
        if (finished > 0) rate = BigDecimal.valueOf(returned * 100).divide(BigDecimal.valueOf(finished), 2, RoundingMode.HALF_UP);
        return Input.values("itemTotal", total, "itemCounts", breakdown, "returned", returned,
                "rejected", rejected, "finished", finished, "successRate", rate);
    }
}
