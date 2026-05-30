package com.likelion.likelioncrud.post.application;

import com.likelion.likelioncrud.common.exception.BusinessException;
import com.likelion.likelioncrud.common.response.code.ErrorCode;
import com.likelion.likelioncrud.member.domain.Member;
import com.likelion.likelioncrud.member.domain.Part;
import com.likelion.likelioncrud.member.domain.repository.MemberRepository;
import com.likelion.likelioncrud.post.api.dto.request.PostSaveRequestDto;
import com.likelion.likelioncrud.post.api.dto.request.PostUpdateRequestDto;
import com.likelion.likelioncrud.post.api.dto.response.PostInfoResponseDto;
import com.likelion.likelioncrud.post.domain.Post;
import com.likelion.likelioncrud.post.domain.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final MemberRepository memberRepository;
    private final PostRepository postRepository;

    // 게시물 저장
    @Transactional
    public void postSave(Long userId, PostSaveRequestDto postSaveRequestDto) {
        Member member = findMemberById(userId);

        checkBackendPermission(member);

        Post post = Post.builder()
                .title(postSaveRequestDto.title())
                .contents(postSaveRequestDto.contents())
                .member(member)
                .build();

        postRepository.save(post);
    }

    // 특정 작성자가 작성한 게시글 목록을 조회
    public Page<PostInfoResponseDto> postFindMember(Long userId, Pageable pageable) {
        Member member = findMemberById(userId);
        checkNotAiPermission(member);
        Page<Post> posts = postRepository.findByMember(member, pageable);
        return posts.map(PostInfoResponseDto::from);
    }

    // 게시물 수정
    @Transactional
    public void postUpdate(Long userId, Long postId, PostUpdateRequestDto postUpdateRequestDto)
    {
        Member member = findMemberById(userId);
        checkBackendPermission(member);
        Post post = findPostById(postId);
        checkPostOwner(post, member);
        post.update(postUpdateRequestDto);
    }

    // 게시물 삭제
    @Transactional
    public void postDelete(Long userId, Long postId) {
        Member member = findMemberById(userId);
        checkBackendPermission(member);
        Post post = findPostById(postId);
        checkPostOwner(post, member);
        postRepository.delete(post);
    }

    // 회원 조회 공통 메서드
    private Member findMemberById(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.MEMBER_NOT_FOUND_EXCEPTION,
                        ErrorCode.MEMBER_NOT_FOUND_EXCEPTION.getMessage() + memberId
                ));
    }

    // 게시글 조회 공통 메서드
    private Post findPostById(Long postId) {
        return postRepository.findById(postId)
                .orElseThrow(()-> new BusinessException(
                        ErrorCode.POST_NOT_FOUND_EXCEPTION,
                        ErrorCode.POST_NOT_FOUND_EXCEPTION.getMessage() + postId
                ));
    }

    // 권한 검사 공통 메서드 다른 방식도 있으삼. 아예 접근도 못하게 하는 방법 있으삼.
    private void checkBackendPermission(Member member) {
        if (member.getPart() != Part.BACKEND) { // BACKEND 파트가 아니면!
            throw new BusinessException(
                    ErrorCode.FORBIDDEN_EXCEPTION,
                    ErrorCode.FORBIDDEN_EXCEPTION.getMessage()
            );
        }
    }

    // AI 파트만 접근 제한
    private void checkNotAiPermission(Member member) {
        if (member.getPart() == Part.AI){
            throw new BusinessException(
                    ErrorCode.FORBIDDEN_EXCEPTION,
                    ErrorCode.FORBIDDEN_EXCEPTION.getMessage()
            );
        }
    }

    // 로그인한 본인이 아닌 경우
    private void checkPostOwner(Post post, Member member) {
        if(!Objects.equals(post.getMember().getMemberId(), member.getMemberId())) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN_EXCEPTION,
                    ErrorCode.FORBIDDEN_EXCEPTION.getMessage()
            );
        }
    }

}