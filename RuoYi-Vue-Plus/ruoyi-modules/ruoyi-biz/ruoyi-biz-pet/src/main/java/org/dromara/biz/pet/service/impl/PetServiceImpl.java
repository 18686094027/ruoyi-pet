package org.dromara.biz.pet.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.pet.entity.Pet;
import org.dromara.biz.pet.mapper.PetMapper;
import org.dromara.biz.pet.service.PetService;
import org.springframework.stereotype.Service;

@Service
public class PetServiceImpl extends ServiceImpl<PetMapper, Pet> implements PetService {
}
