package com.notgae.findsomething.marker.entity;

import com.notgae.findsomething.baseEntity.BaseMapEntity;
import com.notgae.findsomething.marker.dtos.LostItemRequestDto;
import com.notgae.findsomething.marker.enums.Category;
import com.notgae.findsomething.marker.enums.UserMarkerStatus;
import com.notgae.findsomething.member.Member;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.SQLRestriction;
import org.locationtech.jts.geom.Point;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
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
    @BatchSize(size = 100)
    @Builder.Default
    private List<String> images = new ArrayList<>();

    public static UserMarker of(LostItemRequestDto request,
                                Member member, String address, String sido, String sigungu,
                                String eupmyeondong, Point locationPoint) {
        return UserMarker.builder()
                .user(member)
                .name(request.name())
                .description(request.description())
                .category(request.category())
                .lostDate(request.lostDate())
                .address(address)
                .sido(sido)
                .sigungu(sigungu)
                .eupmyeondong(eupmyeondong)
                .latitude(request.latitude())
                .longitude(request.longitude())
                .location(locationPoint)
                .lostLocationDetail(request.locationDetail())
                .images(request.images())
                .build();
    }

    public List<String> getImages() {
        if (this.images == null) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(this.images); // 외부에서 .add() 나 .clear() 시도 시 예외 발생!
    }

    public String getFirstImage() {
        return (this.images != null && !this.images.isEmpty()) ? this.images.get(0) : null;
    }

    public boolean hasImages() {
        return this.images != null && !this.images.isEmpty();
    }

    // 3. 상태를 변경하는 의미 있는 메서드들을 만듭니다 (Tell, Don't Ask)
    public void clearImages() {
        if (this.images != null) {
            this.images.clear();
        }
    }

    public void markAsDeleted() {
        this.isDeleted = true;
    }

    public void changeStatus(UserMarkerStatus newStatus) {
        this.status = newStatus;
    }

    // 4. 권한 확인 로직도 엔티티가 직접 판단하게 합니다.
    public boolean isOwner(Long memberId) {
        return this.user != null && this.user.getId().equals(memberId);
    }
}