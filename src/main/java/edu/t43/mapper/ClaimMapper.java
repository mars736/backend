package edu.t43.mapper;

import edu.t43.dto.ClaimQuery;
import edu.t43.entity.ClaimApplication;
import edu.t43.entity.ClaimProof;
import edu.t43.entity.User;
import edu.t43.vo.ClaimDetailVO;
import edu.t43.vo.ClaimLogVO;
import edu.t43.vo.ClaimSummaryVO;
import edu.t43.vo.ProofVO;
import edu.t43.vo.UserVO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ClaimMapper {
    User account(String username);
    UserVO user(long id);
    int insertUser(User user);
    int insertClaim(ClaimApplication claim);
    List<ClaimSummaryVO> mine(ClaimQuery filters);
    long countMine(ClaimQuery filters);
    ClaimDetailVO claim(long id);
    List<ProofVO> proofs(long id);
    List<ClaimLogVO> logs(long id);
    int insertProof(ClaimProof proof);
    int pendingProof(@Param("id") long id, @Param("studentId") long studentId);
    int changeClaim(@Param("id") long id, @Param("oldStatus") int oldStatus, @Param("status") int status);
    int logClaim(@Param("id") long id, @Param("operatorId") long operatorId,
                 @Param("oldStatus") Integer oldStatus, @Param("status") int status, @Param("remark") String remark);
}
