package org.dromara.biz.appointment.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.appointment.entity.Appointment;
import org.dromara.biz.appointment.mapper.AppointmentMapper;
import org.dromara.biz.appointment.service.AppointmentService;
import org.springframework.stereotype.Service;

@Service
public class AppointmentServiceImpl extends ServiceImpl<AppointmentMapper, Appointment> implements AppointmentService {
}
