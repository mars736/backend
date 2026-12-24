package edu.t43.mapper;

import edu.t43.dto.ReturnQuery;
import edu.t43.dto.ReviewQuery;
import edu.t43.entity.ReturnRecord;
import edu.t43.entity.ReviewRecord;
import edu.t43.entity.StorageTransfer;
import edu.t43.vo.PendingReturnVO;
import edu.t43.vo.ReturnReceiptVO;
import edu.t43.vo.ReturnVO;
import edu.t43.vo.ReviewDetailVO;
import edu.t43.vo.ReviewSummaryVO;
import edu.t43.vo.StatusCountVO;
import edu.t43.vo.TransferVO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

// 声明审核、交接、归还和统计的数据访问方法。MyBatis 通过接口全名和方法名查找 XML 中的 SQL。
@Mapper
public interface ReviewMapper {
    // 分页查询待审核申请或审核历史。tab 指定分类，offset 和 pageSize 控制分页。
    List<ReviewSummaryVO> reviews(ReviewQuery query);
    // 统计符合当前审核分类的申请总数，沿用列表筛选条件，不限制页大小。
    long countReviews(ReviewQuery query);
    // 按申请编号查询审核详情。补充凭证由 ClaimMapper.proofs 单独查询。
    ReviewDetailVO detail(long id);
    // 保存审核结果和意见，返回插入的行数。申请和物品状态由其他 Mapper 更新。
    int insertReview(ReviewRecord review);
    // 保存物品交接记录，将新生成的交接编号回填到 transfer.id。
    int insertTransfer(StorageTransfer transfer);
    // 查询物品交接历史。ItemService.detail 仅在管理端详情中调用此方法。
    List<TransferVO> transfers(long itemId);
    // 查询待归还物品及当前保管点，可按申请编号筛选。
    List<PendingReturnVO> pending(ReturnQuery query);
    // 统计待归还物品总数，复用 pendingFrom 中的查询条件。
    long countPending(ReturnQuery query);
    // 查询已归还物品，返回领取学生、经办保管员、归还地点和时间。
    List<ReturnVO> returns(ReturnQuery query);
    // 统计已归还物品总数，复用 returnFrom 中的查询条件。
    long countReturns(ReturnQuery query);
    // 保存归还记录，将新生成的归还编号回填到 returned.id。
    int insertReturn(ReturnRecord returned);
    // 查询归还回执，按归还记录编号获取归还时间。
    ReturnReceiptVO returnDetail(long id);
    // 按物品状态分组统计数量，每个状态对应一条 StatusCountVO。
    List<StatusCountVO> itemCounts();
    // 按申请状态统计数量。状态 4 表示已领取，状态 2 表示已驳回。
    long countClaims(int status);
    // 记录物品状态变化。首次登记没有旧状态，使用可为空的 Integer 接收 oldStatus。
    int logItem(@Param("id") long id, @Param("operatorId") long operatorId,
                @Param("oldStatus") Integer oldStatus, @Param("status") int status, @Param("remark") String remark);
}
