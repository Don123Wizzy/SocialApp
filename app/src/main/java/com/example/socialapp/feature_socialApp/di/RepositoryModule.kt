package com.example.socialapp.feature_socialApp.di

import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.data.repository.CommentRepositoryImpl
import com.example.socialapp.feature_socialApp.fearure_commentBottomSheet.domain.repository.CommentRepository
import com.example.socialapp.feature_socialApp.feature_Interests.data.repository.InterestRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_Interests.domain.repository.InterestRepository
import com.example.socialapp.feature_socialApp.feature_UserProfile.data.repository.UserProfileRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_UserProfile.domain.repository.UserProfileRepository
import com.example.socialapp.feature_socialApp.feature_block.data.repository.BlockRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_block.domain.repository.BlockRepository
import com.example.socialapp.feature_socialApp.feature_communication.data.repository.CommunicationRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_communication.domain.repository.CommunicationRepository
import com.example.socialapp.feature_socialApp.feature_completeProfile.data.repository.CompleteProfileRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_completeProfile.domain.repository.CompleteProfileRepository
import com.example.socialapp.feature_socialApp.feature_conversations.data.repository.ConversationRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_conversations.domain.repository.ConversationRepository
import com.example.socialapp.feature_socialApp.feature_createPost.data.PostRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_createPost.domain.repository.PostRepository
import com.example.socialapp.feature_socialApp.feature_create_acct.data.repository.CreateAcctRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_create_acct.domain.repository.CreateAcctRepository
import com.example.socialapp.feature_socialApp.feature_discover_users.data.repository.DiscoverUserRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_discover_users.domain.repository.DiscoverUserRepository
import com.example.socialapp.feature_socialApp.feature_editProfile.data.repository.SaveRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_editProfile.domain.repository.SaveRepository
import com.example.socialapp.feature_socialApp.feature_friend_list.data.FriendListRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_friend_list.domain.repository.FriendListRepository
import com.example.socialapp.feature_socialApp.feature_homeFragment.data.repository.HomeFeedRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_homeFragment.domain.repository.HomeFeedRepository
import com.example.socialapp.feature_socialApp.feature_imageEditActivity.data.repository.ImageRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_imageEditActivity.domain.repository.ImageRepository
import com.example.socialapp.feature_socialApp.feature_login.data.repository.EmailVerificationRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_login.data.repository.LoginRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_login.domain.repository.EmailVerificationRepository
import com.example.socialapp.feature_socialApp.feature_login.domain.repository.LoginRepository
import com.example.socialapp.feature_socialApp.feature_notification.data.NotificationRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_notification.domain.repository.NotificationRepository
import com.example.socialapp.feature_socialApp.feature_other_user_profile.data.respository.OtherUserProfileRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_other_user_profile.domain.repository.OtherUserProfileRepository
import com.example.socialapp.feature_socialApp.feature_profileFragment.data.UserDetailRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_profileFragment.domain.repository.UserDetailRepository
import com.example.socialapp.feature_socialApp.feature_report.data.repository.ReportRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_report.domain.repository.ReportRepository
import com.example.socialapp.feature_socialApp.feature_search_fragment.data.repository.SearchRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_search_fragment.domain.repository.SearchRepository
import com.example.socialapp.feature_socialApp.feature_settings.data.AccountDeletionRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_settings.data.AccountRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_settings.data.SettingsRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.AccountDeletionRepository
import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.AccountRepository
import com.example.socialapp.feature_socialApp.feature_settings.domain.repository.SettingsRepository
import com.example.socialapp.feature_socialApp.feature_terms.data.repository.TermsRepositoryImpl
import com.example.socialapp.feature_socialApp.feature_terms.domain.repository.TermsRepository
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

     @Binds
     abstract fun bindInterestRepository (impl : InterestRepositoryImpl) : InterestRepository

     @Binds
     abstract fun bindDiscoverUserRepository (impl : DiscoverUserRepositoryImpl) : DiscoverUserRepository

    @Binds
    abstract fun bindCommunicationUserRepository (impl : CommunicationRepositoryImpl) : CommunicationRepository

    @Binds
    abstract fun bindConversationRepository (impl : ConversationRepositoryImpl) : ConversationRepository

    @Binds
    abstract fun bindNotificationRepository(impl: NotificationRepositoryImpl): NotificationRepository

    @Binds
    abstract fun bindFriendListRepository(impl : FriendListRepositoryImpl) : FriendListRepository

    @Binds
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository
    
    @Binds
    abstract fun bindAccountDeletionRepository(impl: AccountDeletionRepositoryImpl): AccountDeletionRepository

    // RepositoryModule: add alongside the others
    @Binds
    abstract fun bindReportRepository(impl: ReportRepositoryImpl): ReportRepository

    // RepositoryModule
    @Binds
    abstract fun bindEmailVerificationRepository(impl: EmailVerificationRepositoryImpl): EmailVerificationRepository

    @Binds
    abstract fun bindBlockRepository(impl : BlockRepositoryImpl) : BlockRepository

    @Binds
    abstract fun bindTermsRepository(impl: TermsRepositoryImpl): TermsRepository
}