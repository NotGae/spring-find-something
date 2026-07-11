package com.notgae.findsomething.baseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Getter
@MappedSuperclass // 1. 이 클래스를 상속받는 자식 엔티티에게 매핑 정보(컬럼)만 제공함
@SuperBuilder // ✅ 자식 엔티티에서 @SuperBuilder를 쓰려면 부모에도 필수입니다.
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class) // 2. JPA에게 "이 엔티티는 시간 감시가 필요해"라고 알림
public abstract class BaseTimeEntity {

    @CreatedDate // 3. 데이터 생성 시 자동으로 시간 저장
    @Column(name = "created_at", updatable = false) // 생성일은 수정 불가
    private LocalDateTime createdAt;

    @LastModifiedDate // 4. 데이터 수정 시 자동으로 시간 업데이트
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}