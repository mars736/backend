package edu.t43.service;

import edu.t43.common.Input;
import edu.t43.common.PageResult;
import edu.t43.dto.ClaimQuery;
import edu.t43.dto.LoginForm;
import edu.t43.dto.RegisterForm;
import edu.t43.entity.ClaimApplication;
import edu.t43.entity.ClaimProof;
import edu.t43.entity.User;
import edu.t43.exception.BusinessException;
import edu.t43.mapper.ClaimMapper;
import edu.t43.mapper.ItemMapper;
import edu.t43.mapper.ReviewMapper;
import edu.t43.security.Auth;
import edu.t43.vo.ClaimDetailVO;
import edu.t43.vo.ClaimLogVO;
import edu.t43.vo.ClaimStatusVO;
import edu.t43.vo.ClaimSummaryVO;
import edu.t43.vo.LoginVO;
import edu.t43.vo.ProofReceiptVO;
import edu.t43.vo.RegisterVO;
import edu.t43.vo.UserVO;
import java.util.List;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimService {
    private final ClaimMapper mapper;
    private final ItemMapper items;
    private final ReviewMapper reviews;
    private final Auth auth;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();

    public ClaimService(ClaimMapper mapper, ItemMapper items, ReviewMapper reviews, Auth auth) {
        this.mapper = mapper;
        this.items = items;
        this.reviews = reviews;
        this.auth = auth;
    }

    public RegisterVO register(RegisterForm form) {
        String username = Input.text(form.username, "账号", 4, 30);
        String password = form.password;
        if (password == null || password.length() < 8 || password.length() > 20 || password.isBlank()) {
            throw new BusinessException(400, "密码应为 8～20 个字符");
        }
        String display = Input.text(form.displayName, "显示名", 1, 30);
        if (mapper.account(username) != null) throw new BusinessException(409, "账号已存在");
        User user = new User();
        user.username = username;
        user.passwordHash = passwords.encode(password);
        user.displayName = display;
        mapper.insertUser(user);
        return new RegisterVO(user.id);
    }

    public LoginVO login(LoginForm form) {
        String username = Input.text(form.username, "账号", 1, 30);
        String password = form.password;
        User row = mapper.account(username);
        if (row == null || password == null || password.length() > 20 || !passwords.matches(password, row.passwordHash)) {
            throw new BusinessException(401, "账号或密码错误");
        }
        long id = row.id;
        return new LoginVO(auth.issue(id, row.role), me(id));
    }

    public UserVO me(long id) {
        return Input.exists(mapper.user(id));
    }

    @Transactional
    public ClaimStatusVO submit(long studentId, Long itemId, String claimReason) {
        Input.id(itemId);
        String reason = Input.text(claimReason, "认领说明", 1, 500);
        Input.changed(items.changeItem(itemId, 1, 2));
        ClaimApplication claim = new ClaimApplication();
        claim.itemId = itemId;
        claim.studentId = studentId;
        claim.claimReason = reason;
        mapper.insertClaim(claim);
        long claimId = claim.id;
        mapper.logClaim(claimId, studentId, null, 0, "已提交申请");
        reviews.logItem(itemId, studentId, 1, 2, "收到认领申请");
        return new ClaimStatusVO(claimId, 0);
    }

    public PageResult<ClaimSummaryVO> mine(long user, Integer status, int page, int size) {
        Input.range(status, 0, 4, "状态");
        ClaimQuery query = new ClaimQuery(page, size);
        query.studentId = user;
        query.status = status;
        return new PageResult<>(mapper.mine(query), mapper.countMine(query), query);
    }

    private ClaimDetailVO owned(long id, long student) {
        ClaimDetailVO claim = Input.exists(mapper.claim(Input.id(id)));
        if (claim.studentId != student) throw new BusinessException(403, "只能查看自己的申请");
        return claim;
    }

    public ClaimDetailVO detail(long id, long student) {
        ClaimDetailVO claim = owned(id, student);
        long status = claim.status;
        if (status != 1 && status != 4) {
            claim.storageName = null;
            claim.storageAddress = null;
        }
        claim.proofs = mapper.proofs(id);
        return claim;
    }

    public List<ClaimLogVO> logs(long id, long student) {
        owned(id, student);
        return mapper.logs(id);
    }

    @Transactional
    public ProofReceiptVO proof(long id, long student, String content) {
        owned(id, student);
        String clean = Input.text(content, "补充凭证", 1, 500);
        Input.changed(mapper.pendingProof(id, student));
        ClaimProof proof = new ClaimProof();
        proof.claimId = id;
        proof.content = clean;
        mapper.insertProof(proof);
        return new ProofReceiptVO(proof.id);
    }

    @Transactional
    public ClaimStatusVO withdraw(long id, long student) {
        ClaimDetailVO claim = owned(id, student);
        long itemId = claim.itemId;
        Input.changed(mapper.changeClaim(id, 0, 3));
        Input.changed(items.changeItem(itemId, 2, 1));
        mapper.logClaim(id, student, 0, 3, "已撤回申请");
        reviews.logItem(itemId, student, 2, 1, "认领申请撤回");
        return new ClaimStatusVO(id, 3);
    }
}
