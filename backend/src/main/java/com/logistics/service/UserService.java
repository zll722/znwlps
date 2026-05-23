package com.logistics.service;

import com.logistics.common.PageResult;
import com.logistics.dto.AdminUserDTO;
import com.logistics.dto.PageQueryDTO;
import com.logistics.entity.Address;
import com.logistics.entity.User;
import com.logistics.vo.UserVO;

import java.util.List;

public interface UserService {

    PageResult<UserVO> pageUsers(PageQueryDTO query, Integer role);

    void createUser(AdminUserDTO dto, Integer role);

    void updateUser(Long userId, AdminUserDTO dto);

    void updateUserStatus(Long userId, Integer status);

    void deleteUser(Long userId);

    UserVO getUserInfo(Long userId);

    void updateProfile(Long userId, User user);

    List<Address> listAddresses(Long userId);

    void saveAddress(Long userId, Address address);

    void updateAddress(Long userId, Address address);

    void deleteAddress(Long userId, Long addressId);

    UserVO auditDriver(Long driverId, Integer authStatus, String remark);
}
