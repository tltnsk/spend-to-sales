package com.spendtosales.attribution.repository;

import com.spendtosales.attribution.entity.Signup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SignupRepository extends JpaRepository<Signup, UUID> {
}