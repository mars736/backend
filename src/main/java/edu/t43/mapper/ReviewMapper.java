package edu.t43.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface ReviewMapper {
    List<Map<String, Object>> reviews(Map<String, Object> query);
    long countReviews(Map<String, Object> query);
    Map<String, Object> detail(long id);
    int insertReview(Map<String, Object> review);
    int insertTransfer(Map<String, Object> transfer);
    List<Map<String, Object>> transfers(long itemId);
    List<Map<String, Object>> pending(Map<String, Object> query);
    long countPending(Map<String, Object> query);
    List<Map<String, Object>> returns(Map<String, Object> query);
    long countReturns(Map<String, Object> query);
    int insertReturn(Map<String, Object> returned);
    Map<String, Object> returnDetail(long id);
    List<Map<String, Object>> itemCounts();
    long countClaims(int status);
    int logItem(@Param("id") long id, @Param("operatorId") long operatorId,
                @Param("oldStatus") Integer oldStatus, @Param("status") int status, @Param("remark") String remark);
}
