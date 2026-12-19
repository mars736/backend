package edu.t43.service;

import edu.t43.common.Input;
import edu.t43.common.PageResult;
import edu.t43.dto.ItemQuery;
import edu.t43.entity.Category;
import edu.t43.entity.ItemNotice;
import edu.t43.entity.LostItem;
import edu.t43.entity.StorageLocation;
import edu.t43.exception.BusinessException;
import edu.t43.mapper.ItemMapper;
import edu.t43.mapper.ReviewMapper;
import edu.t43.util.Photos;
import edu.t43.vo.ItemDetailVO;
import edu.t43.vo.ItemStatusVO;
import edu.t43.vo.ItemSummaryVO;
import edu.t43.vo.NoticeVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Service
public class ItemService {
    private final ItemMapper mapper;
    private final ReviewMapper reviews;
    private final Photos photos;
    private final TransactionTemplate transactions;

    public ItemService(ItemMapper mapper, ReviewMapper reviews, Photos photos, TransactionTemplate transactions) {
        this.mapper = mapper;
        this.reviews = reviews;
        this.photos = photos;
        this.transactions = transactions;
    }

    private LostItem itemData(String itemName, long categoryId, long storageId, String foundLocation,
                                         String foundTime, String description, String hiddenFeature) {
        if (mapper.countCategory(Input.id(categoryId)) == 0 || mapper.countLocation(Input.id(storageId)) == 0) {
            throw new BusinessException(400, "请选择已有分类和保管点");
        }
        LostItem item = new LostItem();
        item.itemName = Input.text(itemName, "物品名称", 1, 60);
        item.categoryId = categoryId;
        item.storageId = storageId;
        item.foundLocation = Input.text(foundLocation, "拾获地点", 1, 100);
        item.foundTime = Input.dateTime(foundTime);
        item.description = Input.text(description, "公开描述", 0, 500);
        item.hiddenFeature = Input.text(hiddenFeature, "隐藏特征", 1, 500);
        return item;
    }

    public ItemStatusVO save(Long id, long keeper, String itemName, long categoryId, long storageId,
                                    String foundLocation, String foundTime, String description,
                                    String hiddenFeature, MultipartFile image) {
        LostItem row = itemData(itemName, categoryId, storageId, foundLocation, foundTime, description, hiddenFeature);
        String newImage = photos.save(image);
        String oldImage;
        try {
            oldImage = transactions.execute(transaction -> {
                if (id == null) {
                    row.imageUrl = newImage;
                    row.operatorId = keeper;
                    mapper.insertItem(row);
                    reviews.logItem(row.id, keeper, null, 0, "登记失物");
                    return null;
                }
                LostItem old = Input.exists(mapper.lockItem(Input.id(id)));
                if (old.status != 0) throw new BusinessException(409, "已发布物品不能编辑草稿");
                row.id = id;
                row.imageUrl = newImage == null ? old.imageUrl : newImage;
                mapper.editItem(row);
                return old.imageUrl;
            });
        } catch (RuntimeException e) {
            photos.removeDraft(newImage);
            throw e;
        }
        if (newImage != null) photos.removeDraft(oldImage);
        return new ItemStatusVO(row.id, 0);
    }

    public NoticeVO publish(long id, long keeper, String hint) {
        ItemNotice notice = new ItemNotice();
        notice.itemId = Input.id(id);
        notice.operatorId = keeper;
        notice.claimHint = Input.text(hint, "认领提示", 0, 500);
        LostItem published = new LostItem();
        try {
            transactions.executeWithoutResult(transaction -> {
                LostItem item = Input.exists(mapper.lockItem(id));
                Input.changed(mapper.changeItem(id, 0, 1));
                mapper.insertNotice(notice);
                reviews.logItem(id, keeper, 0, 1, "发布公示");
                published.imageUrl = item.imageUrl;
                photos.publish(item.imageUrl);
            });
        } catch (RuntimeException e) {
            photos.removePublished(published.imageUrl);
            throw e;
        }
        photos.removeDraft(published.imageUrl);
        return new NoticeVO(notice.id, id, 1);
    }

    public PageResult<ItemSummaryVO> list(boolean manage, String itemName, Long categoryId, Long storageId,
                                    String location, String from, String to, Integer status, int page, int size) {
        if (categoryId != null) Input.id(categoryId);
        if (storageId != null) Input.id(storageId);
        Input.range(status, 0, 4, "状态");
        LocalDate start = Input.date(from);
        LocalDate end = Input.date(to);
        if (start != null && end != null && start.isAfter(end)) {
            throw new BusinessException(400, "请检查日期范围");
        }
        ItemQuery query = new ItemQuery(page, size);
        query.manage = manage;
        query.itemName = Input.text(itemName, "物品名称", 0, 60);
        query.categoryId = categoryId;
        query.storageId = storageId;
        query.foundLocation = Input.text(location, "拾获地点", 0, 100);
        query.startTime = start == null ? null : start.atStartOfDay();
        query.endTime = end == null ? null : end.plusDays(1).atStartOfDay();
        query.status = status;
        return new PageResult<>(mapper.list(query), mapper.count(query), query);
    }

    public ItemDetailVO detail(long id, boolean manage) {
        ItemDetailVO item = Input.exists(mapper.detail(Input.id(id), manage));
        if (manage) item.transfers = reviews.transfers(id);
        return item;
    }

    public List<Category> categories() {
        return mapper.categories();
    }

    public List<StorageLocation> locations() {
        return mapper.locations();
    }

    public Category addCategory(String value) {
        Category row = new Category();
        row.name = Input.text(value, "分类名称", 1, 30);
        mapper.insertCategory(row);
        return row;
    }

    public StorageLocation addLocation(String name, String address) {
        StorageLocation row = new StorageLocation();
        row.name = Input.text(name, "保管点名称", 1, 60);
        row.address = Input.text(address, "保管点地址", 1, 150);
        mapper.insertLocation(row);
        return row;
    }
}
