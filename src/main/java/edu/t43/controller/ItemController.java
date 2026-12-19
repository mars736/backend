package edu.t43.controller;

import edu.t43.common.PageResult;
import edu.t43.common.Result;
import edu.t43.dto.CategoryForm;
import edu.t43.dto.LocationForm;
import edu.t43.dto.PublishForm;
import edu.t43.entity.Category;
import edu.t43.entity.StorageLocation;
import edu.t43.exception.BusinessException;
import edu.t43.security.Auth;
import edu.t43.service.ItemService;
import edu.t43.vo.ItemDetailVO;
import edu.t43.vo.ItemStatusVO;
import edu.t43.vo.ItemSummaryVO;
import edu.t43.vo.NoticeVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ItemController {
    private final ItemService items;

    public ItemController(ItemService items) {
        this.items = items;
    }

    @PostMapping("/items")
    public Result<ItemStatusVO> add(@RequestParam String itemName, @RequestParam long categoryId, @RequestParam long storageId,
                         @RequestParam String foundLocation, @RequestParam String foundTime,
                         @RequestParam(required = false) String description, @RequestParam String hiddenFeature,
                         @RequestParam(required = false) MultipartFile image, HttpServletRequest request) {
        long user = Auth.require(request, Auth.KEEPER);
        return Result.ok(items.save(null, user, itemName, categoryId, storageId, foundLocation, foundTime, description, hiddenFeature, image));
    }

    @PutMapping("/items/{id}")
    public Result<ItemStatusVO> edit(@PathVariable long id, @RequestParam String itemName, @RequestParam long categoryId,
                          @RequestParam long storageId, @RequestParam String foundLocation, @RequestParam String foundTime,
                          @RequestParam(required = false) String description, @RequestParam String hiddenFeature,
                          @RequestParam(required = false) MultipartFile image, HttpServletRequest request) {
        long user = Auth.require(request, Auth.KEEPER);
        return Result.ok(items.save(id, user, itemName, categoryId, storageId, foundLocation, foundTime, description, hiddenFeature, image));
    }

    @PostMapping("/items/{id}/publish")
    public Result<NoticeVO> publish(@PathVariable long id, @RequestBody(required = false) PublishForm form, HttpServletRequest request) {
        return Result.ok(items.publish(id, Auth.require(request, Auth.KEEPER), form == null ? null : form.claimHint));
    }

    private boolean management(String scope, HttpServletRequest request) {
        if ("manage".equals(scope)) {
            Auth.require(request, Auth.KEEPER);
            return true;
        }
        if (scope != null && !"hall".equals(scope)) throw new BusinessException(400, "查询范围不正确");
        return false;
    }

    @GetMapping("/items")
    public Result<PageResult<ItemSummaryVO>> list(@RequestParam(required = false) String scope, @RequestParam(required = false) String itemName,
                          @RequestParam(required = false) Long categoryId, @RequestParam(required = false) Long storageId,
                          @RequestParam(required = false) String foundLocation, @RequestParam(required = false) String startDate,
                          @RequestParam(required = false) String endDate, @RequestParam(required = false) Integer status,
                          @RequestParam(defaultValue = "1") int pageNum, @RequestParam(defaultValue = "10") int pageSize,
                          HttpServletRequest request) {
        return Result.ok(items.list(management(scope, request), itemName, categoryId, storageId, foundLocation,
                startDate, endDate, status, pageNum, pageSize));
    }

    @GetMapping("/items/{id}")
    public Result<ItemDetailVO> detail(@PathVariable long id, @RequestParam(required = false) String scope, HttpServletRequest request) {
        return Result.ok(items.detail(id, management(scope, request)));
    }

    @GetMapping("/categories")
    public Result<List<Category>> categories() { return Result.ok(items.categories()); }

    @PostMapping("/categories")
    public Result<Category> addCategory(@RequestBody CategoryForm form, HttpServletRequest request) {
        Auth.require(request, Auth.KEEPER);
        return Result.ok(items.addCategory(form.name));
    }

    @GetMapping("/storage-locations")
    public Result<List<StorageLocation>> locations() { return Result.ok(items.locations()); }

    @PostMapping("/storage-locations")
    public Result<StorageLocation> addLocation(@RequestBody LocationForm form, HttpServletRequest request) {
        Auth.require(request, Auth.KEEPER);
        return Result.ok(items.addLocation(form.name, form.address));
    }
}
