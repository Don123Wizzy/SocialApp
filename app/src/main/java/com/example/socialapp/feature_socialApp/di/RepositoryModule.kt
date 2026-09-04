package com.example.socialapp.feature_socialApp.di

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.data.repository.CommentRepositoryImpl
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import com.example.socialapp.feature_socialApp.feature_UserProfile.data.repository.UserProfileRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.repository.UserProfileRepository
import com.example.socialapp.feature_socialApp.feature_completeProfile.data.repository.CompleteProfileRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_completeProfile.domain.repository.CompleteProfileRepository
import com.example.socialapp.feature_socialApp.feature_createPost.data.PostRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_createPost.domain.repository.PostRepository
import com.example.socialapp.feature_socialApp.feature_create_acct.data.repository.CreateAcctRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.repository.CreateAcctRepository
import com.example.socialapp.feature_socialApp.feature_editProfile.data.repository.SaveRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_editProfile.domain.repository.SaveRepository
import com.example.socialapp.feature_socialApp.feature_homeFragment.data.repository.HomeFeedRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import com.example.socialapp.feature_socialApp.feature_imageEditActivity.data.repository.ImageRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_imageEditActivity.domain.repository.ImageRepository
import com.example.socialapp.feature_socialApp.feature_login.data.repository.LoginRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_login.domain.repository.LoginRepository
import com.example.socialapp.feature_socialApp.feature_other_user_profile.data.respository.OtherUserProfileRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository.OtherUserProfileRepository
import com.example.socialapp.feature_socialApp.feature_profileFragment.data.UserDetailRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_profileFragment.domain.repository.UserDetailRepository
import com.example.socialapp.feature_socialApp.feature_search_fragment.data.repository.SearchRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.repository.SearchRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent


// a lot of abstract function yh, hilt to the rescue providing implementation for them😂
@Module
@InstallIn(SingletonComponent::class)

abstract class RepositoryModule {

    @Binds
    abstract fun bindLoginRepository(
        impl: LoginRepositoryImpl
    ): LoginRepository


    @Binds
    abstract fun bindCreateAcctRepository(
        impl: CreateAcctRepositoryImpl
    ): CreateAcctRepository

    // This teaches how to provide to bind ImageRepositoryImpl to ImageRepository (check your note(eko excel) for more details)
    // Tells Hilt that whenever an ImageRepository is requested,
    // it should provide an ImageRepositoryImpl.
    @Binds
    abstract fun bindImageRepository(impl: ImageRepositoryImpl) : ImageRepository

    @Binds
    abstract fun bindPostRepository (impl : PostRepositoryImpl) : PostRepository

    @Binds
    abstract fun bindHomeFeedRepository (impl : HomeFeedRepositoryImpl) : HomeFeedRepository

    @Binds
    abstract fun bindCommentFeedRepository (impl : CommentRepositoryImpl) : CommentRepository

    @Binds
    abstract fun bindCompleteProfileRepository (impl : CompleteProfileRepositoryImpl) : CompleteProfileRepository

    @Binds
    abstract fun bindUserDetailRepository (impl : UserDetailRepositoryImpl) : UserDetailRepository

    @Binds
    abstract fun bindUserProfileRepository (impl : UserProfileRepositoryImpl) : UserProfileRepository

     @Binds
     abstract fun bindSaveRepository (impl : SaveRepositoryImpl) : SaveRepository

     @Binds
     abstract fun bindSearchRepository (impl: SearchRepositoryImpl) : SearchRepository

     @Binds
     abstract fun bindOtherUserProfileRepository (impl : OtherUserProfileRepositoryImpl) : OtherUserProfileRepository

}