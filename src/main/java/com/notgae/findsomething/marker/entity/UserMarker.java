package com.notgae.findsomething.marker.entity;

import com.notgae.findsomething.baseEntity.BaseMapEntity;
import com.notgae.findsomething.marker.enums.Category;
import com.notgae.findsomething.marker.enums.UserMarkerStatus;
import com.notgae.findsomething.member.Member;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Table(name = "user_marker")
@DiscriminatorValue("USER") // 대문자 통일 권장
@SuperBuilder // ✅ SuperBuilder 사용 (직접 작성한 생성자 삭제)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("is_deleted = false")
public class UserMarker extends BaseMapEntity {

    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Category category;

    @Column(nullable = false)
    private LocalDate lostDate;

    @Column(nullable = false)
    private String lostLocationDetail;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @ColumnDefault("'ACTIVE'")
    @Builder.Default
    @Setter
    private UserMarkerStatus status = UserMarkerStatus.ACTIVE;

    @Column(name = "is_deleted", nullable = false)
    @ColumnDefault("false")
    @Builder.Default
    @Setter
    private boolean isDeleted = false;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "user_marker_images", joinColumns = @JoinColumn(name = "user_marker_id"))
    @Column(name = "image_url")
    @Builder.Default // ✅ 빌더 사용 시 리스트 초기화 방어
    private List<String> images = new ArrayList<>();
}