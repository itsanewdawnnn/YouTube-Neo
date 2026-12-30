package com.youtubeneo.mediaserviceinterfaces;

import com.youtubeneo.mediaserviceinterfaces.data.CommentGroup;
import io.reactivex.rxjava3.core.Observable;

public interface CommentsService {
    Observable<CommentGroup> getCommentsObserve(String key);
    Observable<Void> toggleLikeObserve(String key);
    Observable<Void> toggleDislikeObserve(String key);
}
