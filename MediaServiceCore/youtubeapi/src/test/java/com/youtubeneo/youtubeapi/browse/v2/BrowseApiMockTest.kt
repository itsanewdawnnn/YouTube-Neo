package com.youtubeneo.youtubeapi.browse.v2

import com.youtubeneo.mediaserviceinterfaces.data.MediaGroup
import com.youtubeneo.youtubeapi.browse.v2.gen.*
import com.youtubeneo.youtubeapi.browse.v2.mock.HomeApiMock
import com.youtubeneo.youtubeapi.browse.v2.mock.HomeApiMock2
import com.youtubeneo.youtubeapi.browse.v2.mock.SubscriptionsApiMock
import com.youtubeneo.youtubeapi.common.helpers.AppClient
import com.youtubeneo.googlecommon.common.helpers.RetrofitHelper
import com.youtubeneo.googlecommon.common.helpers.RetrofitOkHttpHelper
import com.youtubeneo.googlecommon.common.helpers.YouTubeHelper
import com.youtubeneo.youtubeapi.common.models.impl.mediagroup.MediaGroupOptions
import com.youtubeneo.youtubeapi.common.models.impl.mediagroup.ShelfSectionMediaGroup
import com.youtubeneo.youtubeapi.next.v2.gen.WatchNextResultContinuation
import com.youtubeneo.youtubeapi.next.v2.gen.getItems
import com.youtubeneo.youtubeapi.next.v2.gen.getContinuationToken
import com.youtubeneo.youtubeapi.next.v2.gen.getShelves
import com.youtubeneo.youtubeapi.next.v2.mock.MockUtils
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
class BrowseApiMockTest {
    private lateinit var mHomeMockService: BrowseApi
    private lateinit var mHomeMockService2: BrowseApi
    private lateinit var mSubscriptionsMockService: BrowseApi

    @Before
    fun setUp() {
        System.setProperty("javax.net.ssl.trustStoreType", "JKS")
        ShadowLog.stream = System.out
        mHomeMockService = MockUtils.mockWithGson(HomeApiMock::class.java)
        mHomeMockService2 = MockUtils.mockWithGson(HomeApiMock2::class.java)
        mSubscriptionsMockService = MockUtils.mockWithGson(SubscriptionsApiMock::class.java)
        RetrofitOkHttpHelper.disableCompression = true
    }

    @Test
    fun testThatSubsMockContainsMoreThan3ItemsAndContinuation() {
        val subs = getSubscriptionsMock()

        assertTrue("Contains more than 3 items", (subs?.getItems()?.size ?: 0) > 3)
        assertNotNull("Contains continuation token", subs?.getContinuationToken())
    }

    @Test
    fun testThatSubsMockContinuationContainsMoreThan3Items() {
        val continuation = getSubscriptionsMockContinuation()

        assertTrue("Contains more than 3 items", (continuation?.getItems()?.size ?: 0) > 3)
        assertNotNull("Contains continuation token", continuation?.getContinuationToken())
    }

    @Test
    fun testThatSubsMockContainsShorts() {
        val subs = getSubscriptionsMock()

        assertTrue("Contains shorts", (subs?.getShortItems()?.size ?: 0) > 3)
    }

    @Test
    fun testThatTVHomeMockNotEmpty() {
        val home = getHomeMock()

        assertNotNull("Home not empty", home?.getShelves()?.get(3)?.getItems()?.get(2))
    }

    @Test
    fun testThatTVHome2MockNotEmpty() {
        val home = getHome2Mock()

        assertNotNull("Home not empty", home?.getShelves()?.get(2)?.getItems()?.get(1))
    }

    @Test
    fun testThatTVHome2MockHasAllContent() {
        val home = getHome2Mock()

        val rowsOptions = createOptions(MediaGroup.TYPE_HOME)

        home?.getShelves()?.forEachIndexed { index, element ->
            val group = ShelfSectionMediaGroup(element!!, rowsOptions)
            assertTrue("Group $index not empty", !YouTubeHelper.isEmpty(group.mediaItems?.last()))
            if (index == 0) {
                assertTrue("Recommended contains more than two items", (group.mediaItems?.size ?: 0) > 5)
            }
        }
    }

    @Test
    fun testThatTVHomeContinuationMockNotEmpty() {
        val home = getHomeContinuationMock()

        assertNotNull("Home not empty", home?.getShelves()?.get(3)?.getItems()?.get(2))
    }

    @Test
    fun testThatTVHome2ContinuationMockNotEmpty() {
        val home = getHome2ContinuationMock()

        val rowsOptions = createOptions(MediaGroup.TYPE_HOME)

        home?.getShelves()?.forEachIndexed { index, element ->
            val group = ShelfSectionMediaGroup(element!!, rowsOptions)
            assertTrue("Group $index not empty", !YouTubeHelper.isEmpty(group.mediaItems?.last()))
            if (index == 2) {
                assertTrue("Top channels you watch contains more than two items", (group.mediaItems?.size ?: 0) > 5)
            }
        }
    }

    @Test
    fun testThatTVHome2ContinuationHasAllContent() {
        val home = getHome2ContinuationMock()

        assertNotNull("Home not empty", home?.getShelves()?.get(3)?.getItems()?.get(1))
    }

    private fun getSubscriptionsMock(): BrowseResultTV? {
        val subsResult = mSubscriptionsMockService.getBrowseResultTV(BrowseApiHelper.getSubscriptionsQuery(AppClient.TV))

        return RetrofitHelper.get(subsResult)
    }

    private fun getSubscriptionsMockContinuation(): WatchNextResultContinuation? {
        val subsResult = mSubscriptionsMockService.getContinuationResultTV(BrowseApiHelper.getSubscriptionsQuery(AppClient.TV))

        return RetrofitHelper.get(subsResult)
    }

    private fun getHomeMock(): BrowseResultTV? {
        val homeResult = mHomeMockService.getBrowseResultTV(BrowseApiHelper.getHomeQuery(AppClient.TV))

        return RetrofitHelper.get(homeResult)
    }

    private fun getHome2Mock(): BrowseResultTV? {
        val homeResult = mHomeMockService2.getBrowseResultTV(BrowseApiHelper.getHomeQuery(AppClient.TV))

        return RetrofitHelper.get(homeResult)
    }

    private fun getHomeContinuationMock(): WatchNextResultContinuation? {
        val homeResult = mHomeMockService.getContinuationResultTV(BrowseApiHelper.getHomeQuery(AppClient.TV))

        return RetrofitHelper.get(homeResult)
    }

    private fun getHome2ContinuationMock(): WatchNextResultContinuation? {
        val homeResult = mHomeMockService2.getContinuationResultTV(BrowseApiHelper.getHomeQuery(AppClient.TV))

        return RetrofitHelper.get(homeResult)
    }

    private fun createOptions(groupType: Int = MediaGroup.TYPE_SUBSCRIPTIONS): MediaGroupOptions {
        return MediaGroupOptions.create(
            groupType = groupType
        )
    }
}
