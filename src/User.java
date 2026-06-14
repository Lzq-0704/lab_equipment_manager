import java.util.Date;

public class User {
    public int userId;
    public String userNo;
    public String username;
    public String password;
    public int roleId;
    public String phone;
    public Date createdAt;
    public String roleName; // 关联查询用
}

class Device {
    public int devId;
    public String devName;
    public int catId;
    public String specification;
    public String status;
    public String location;
    public Date addTime;
    public String catName; // 关联查询用
}

class BorrowRecord {
    public int recordId;
    public int userId;
    public int devId;
    public Date applyTime;
    public String status;
    public Date borrowDate;
    public Date returnDate;
    public Date actualReturnTime;
    public Integer approverId;
    // 关联显示用
    public String userName;
    public String devName;
    public String approverName;
}

class Category {
    public int catId;
    public String catName;
    public String description;
}

class Role {
    public int roleId;
    public String roleName;
    public String description;
}
