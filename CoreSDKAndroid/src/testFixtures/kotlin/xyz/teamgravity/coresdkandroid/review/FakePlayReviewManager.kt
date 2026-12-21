package xyz.teamgravity.coresdkandroid.review

import android.app.Activity
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.play.core.review.ReviewException
import com.google.android.play.core.review.ReviewInfo
import com.google.android.play.core.review.model.ReviewErrorCode
import com.google.android.play.core.review.ReviewManager as PlayReviewManager

class FakePlayReviewManager : PlayReviewManager {

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    override fun requestReviewFlow(): Task<ReviewInfo> {
        return Tasks.forException(ReviewException(ReviewErrorCode.PLAY_STORE_NOT_FOUND))
    }

    override fun launchReviewFlow(
        activity: Activity,
        reviewInfo: ReviewInfo
    ): Task<Void> {
        return Tasks.forException(ReviewException(ReviewErrorCode.PLAY_STORE_NOT_FOUND))
    }
}
