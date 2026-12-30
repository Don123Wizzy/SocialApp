package com.example.socialapp.feature_socialApp.feature_communication.data.work

/** Keys, tags and names shared by the workers, the scheduler and the ViewModel. */

// MediaWorkKeys defines the names used to pass each job its instructions
object MediaWorkKeys {

    // Input data for SendMessageWorker
    const val MESSAGE_ID = "message_id"
    const val RECEIVER_ID = "receiver_id"
    const val TEXT = "text"
    const val TYPES = "types"   // one MediaType name per attachment, in order
    const val URIS = "uris"     // app-storage copies, deleted after a successful send

    // Input data for UploadAttachmentWorker
    const val INDEX = "index"
    const val URI = "uri"
    const val TYPE = "type"

    const val TAG_SEND = "send_message"

    /** After this many attempts a retryable error becomes a real failure. */
    const val MAX_ATTEMPTS = 5

    /** Where the Cloudinary URL of attachment [index] travels from worker to worker. */
    fun urlKey(index: Int) = "url_$index"

    fun attachmentTag(index: Int) = "attachment_$index"

    fun uniqueWorkName(messageId: String) = "media_message_$messageId"
}