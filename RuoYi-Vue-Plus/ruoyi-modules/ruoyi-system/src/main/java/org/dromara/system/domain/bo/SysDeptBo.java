package org.dromara.system.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.system.domain.SysDept;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

@Data
@AutoMapper(target = SysDept.class, reverseConvertGenerate = false)
public class SysDeptBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long deptId;

    private Long parentId;

    @NotBlank(message = "部门名称不能为空")
    @Size(min = 0, max = 30, message = "部门名称长度不能超过{max}个字符")
    private String deptName;

    @Size(min = 0, max = 100, message = "部门类别编码长度不能超过{max}个字符")
    private String deptCategory;

    private String storeCode;

    private String address;

    private String openTime;

    private String closeTime;

    private Integer isMain;

    @NotNull(message = "显示顺序不能为空")
    private Integer orderNum;

    private Long leader;

    @Size(min = 0, max = 11, message = "联系电话长度不能超过{max}个字符")
    private String phone;

    @Email(message = "邮箱格式不正确")
    @Size(min = 0, max = 50, message = "邮箱长度不能超过{max}个字符")
    private String email;

    private String status;

    private Long belongDeptId;

    private Map<String, Object> params = new HashMap<>();

}
