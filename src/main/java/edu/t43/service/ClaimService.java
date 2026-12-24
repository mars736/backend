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
        String username = Input.text(form.username, "账号", 4, 30);//Input是工具类，此方法用来检查账号长度是否合法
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
        return new RegisterVO(user.id);//告诉前端用户id
    }

    @Transactional//防止注册后立即登录失败，走主库不走从库
    public LoginVO login(LoginForm form) {
        String username = Input.text(form.username, "账号", 1, 30);
        String password = form.password;
        User row = mapper.account(username);
        if (row == null || password == null || password.length() > 20 || !passwords.matches(password, row.passwordHash)) {//matches（）会自动加密原密码
            throw new BusinessException(401, "账号或密码错误");
        }
        long id = row.id;
        return new LoginVO(auth.issue(id, row.role), me(id));
    }//丢给前端token、账户名，展示名，角色
    /*user.role	决定登录后去哪个首页：保管员去 /items、审核员去 /reviews、学生去 /hall；决定顶部显示哪些菜单；路由守卫判断能不能打开某个页面；学生才能在失物详情看到“我要认领”按钮
      user.displayName	右上角头像旁显示姓名，个人资料弹窗里显示“姓名”	Layout.vue:37–43
      user.username	个人资料弹窗里显示“账号”	Layout.vue:43
      user.id	目前前端没有直接显示或使用	随 UserVO 一起返回*/


    public UserVO me(long id) {//存在就返回用户信息，否则抛出异常
        return Input.exists(mapper.user(id));
    }

    @Transactional//提交之前先begin
    public ClaimStatusVO submit(long studentId, Long itemId, String claimReason) {
        Input.id(itemId);//检验是否为正整数
        String reason = Input.text(claimReason, "认领说明", 1, 500);
        Input.changed(items.changeItem(itemId, 1, 2));//items--借用一下你们的mapper，:)
        ClaimApplication claim = new ClaimApplication();//ClaimApplication申请表单实体类
        claim.itemId = itemId;
        claim.studentId = studentId;
        claim.claimReason = reason;
        mapper.insertClaim(claim);
        long claimId = claim.id;//这里由于useGeneratedKeys="true" keyProperty="id"拿到了数据库那边的自增主键，本来这个实体类的id是没有的
        mapper.logClaim(claimId, studentId, null, 0, "已提交申请");
        reviews.logItem(itemId, studentId, 1, 2, "收到认领申请");//更新物品状态日志表
        return new ClaimStatusVO(claimId, 0);
    }

    @Transactional//防止查询我的申请列表时，走从库，导致查询结果不一致
    public PageResult<ClaimSummaryVO> mine(long user, Integer status, int page, int size) {//服务于“我的申请列表”页面
        Input.range(status, 0, 4, "状态");//防止状态超出范围，依旧Input工具类
        ClaimQuery query = new ClaimQuery(page, size);//这里就把偏移量offset给算好了
        query.studentId = user;
        query.status = status;
        return new PageResult<>(mapper.mine(query), mapper.countMine(query), query);//mine方法返回我的申请列表，存的是ClaimSummaryVO的list，countMine方法返回我的申请总数，query是分页查询参数
    }//mapper.mine(query), mapper.countMine(query)，没办法只能用RR

    private ClaimDetailVO owned(long id, long student) {//作用是根据申领id联合查询最详细最全的对某一个物件的认领申请详情（并且属于当前登录的学生，防止学生查看或操作别人的申请）
        ClaimDetailVO claim = Input.exists(mapper.claim(Input.id(id)));//查不到就抛异常
        if (claim.studentId != student) throw new BusinessException(403, "只能查看自己的申请");
        return claim;
    }

    @Transactional//防止学生查看详情时，走从库，导致查询结果不一致
    public ClaimDetailVO detail(long id, long student) {//学生查看自己某一份认领申请的详情
        ClaimDetailVO claim = owned(id, student);
        long status = claim.status;
        if (status != 1 && status != 4) {
            claim.storageName = null;
            claim.storageAddress = null;
        }
        /*只有申请状态为 1（已通过待领取）或 4（已领取）时才保留 storageName 和 storageAddress；其他状态（待审核、已驳回、已撤回）
        这两个字段设为 null。也就是说，批准前学生看不到物品放在哪个保管点、地址在哪里；批准后才看得到。
        防止绕过审核冒领 认领申请提交后，申请人只是“声称物品是自己的”，审核员还没验证。如果这时就返回物品在哪个保管点、地址在哪，学生可能直接去保管点领走，
        绕过审核。批准后才给领取地点*/
        claim.proofs = mapper.proofs(id);
        return claim;
    }

    @Transactional//防止学生查看日志时，走从库，导致查询结果不一致
    public List<ClaimLogVO> logs(long id, long student) {
        owned(id, student);
        return mapper.logs(id);
    }

    @Transactional
    public ProofReceiptVO proof(long id, long student, String content) {
        owned(id, student);//看看申请存不存在或者属不属于你
        String clean = Input.text(content, "补充凭证", 1, 500);
        Input.changed(mapper.pendingProof(id, student));//先更新申请表的proof_count字段（+1）
        ClaimProof proof = new ClaimProof();
        proof.claimId = id;
        proof.content = clean;
        mapper.insertProof(proof);
        return new ProofReceiptVO(proof.id);
    }//返回proof的id，但前端没用到

    @Transactional
    public ClaimStatusVO withdraw(long id, long student) {//学生撤回一份“待审核”的认领申请
        ClaimDetailVO claim = owned(id, student);
        long itemId = claim.itemId;
        Input.changed(mapper.changeClaim(id, 0, 3));//只有申请当前还是 0 待审核时，才改成 3 已撤回。
        // 如果审核员刚好已经审核通过或驳回，status 不再是 0，这条 UPDATE 的影响行数就是 0，Input.changed 会抛出 409，整个事务回滚。
        Input.changed(items.changeItem(itemId, 2, 1));//物品状态从 2 核验中恢复为 1 公示中，因此别的学生又能在大厅看到它并申请认领。
        mapper.logClaim(id, student, 0, 3, "已撤回申请");//更新对申请表的日志
        reviews.logItem(itemId, student, 2, 1, "认领申请撤回");//更新物品状态日志表
        return new ClaimStatusVO(id, 3);//依旧前端没用上
    }
}
