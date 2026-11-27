package com.ronsmart.app.interfaces;

import com.ronsmart.app.models.Coupon;
import java.util.List;

public interface CouponInterface {
    Coupon validateCoupon(String code, double subtotal);
    List<Coupon> getAllCoupons();
    boolean createCoupon(String code, double discountPercent, double minOrder);
    boolean setCouponActive(int couponId, boolean active);
    boolean deleteCoupon(int couponId);
}
