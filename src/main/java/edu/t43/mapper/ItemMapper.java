package edu.t43.mapper;

import edu.t43.dto.ItemQuery;
import edu.t43.entity.Category;
import edu.t43.entity.ItemNotice;
import edu.t43.entity.LostItem;
import edu.t43.entity.StorageLocation;
import edu.t43.vo.ItemDetailVO;
import edu.t43.vo.ItemSummaryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ItemMapper {
    int insertItem(LostItem row);
    int editItem(LostItem row);
    int changeItem(@Param("id") long id, @Param("oldStatus") int oldStatus, @Param("status") int status);
    int returnItem(@Param("id") long id, @Param("storageId") long storageId);
    int moveItem(@Param("id") long id, @Param("fromId") long fromId, @Param("toId") long toId);
    int insertNotice(ItemNotice row);
    List<ItemSummaryVO> list(ItemQuery query);
    long count(ItemQuery query);
    ItemDetailVO detail(@Param("id") long id, @Param("manage") boolean manage);
    LostItem lockItem(long id);
    List<Category> categories();
    List<StorageLocation> locations();
    long countCategory(long id);
    long countLocation(long id);
    int insertCategory(Category row);
    int insertLocation(StorageLocation row);
}
