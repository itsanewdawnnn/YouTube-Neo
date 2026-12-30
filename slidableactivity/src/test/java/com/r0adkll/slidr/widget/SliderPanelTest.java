package com.r0adkll.slidr.widget;

import android.content.Context;
import android.view.MotionEvent;

import com.r0adkll.slidr.model.SlidrConfig;
import com.r0adkll.slidr.model.SlidrPosition;
import com.r0adkll.slidr.util.ViewDragHelper;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;

import java.lang.reflect.Field;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(MockitoJUnitRunner.class)
public class SliderPanelTest {

    @Mock
    Context context;

    @Mock
    MotionEvent motionEvent;

    @Test
    public void testOnInterceptTouchEvent_whenLocked() throws Exception {
        SliderPanel sliderPanel = new SliderPanel(context);
        setField(sliderPanel, "isLocked", true);

        boolean result = sliderPanel.onInterceptTouchEvent(motionEvent);

        assertFalse("Result must be false when isLocked is true", result);
    }

    @Test
    public void testOnInterceptTouchEvent_whenNotLoacked_edgeOnly() throws Exception {
        SliderPanel sliderPanel = Mockito.spy(new SliderPanel(context));

        SlidrConfig slidrConfig = Mockito.mock(SlidrConfig.class);
        Mockito.lenient().when(slidrConfig.isEdgeOnly()).thenReturn(true);
        Mockito.lenient().when(slidrConfig.getPosition()).thenReturn(SlidrPosition.LEFT);
        Mockito.lenient().when(slidrConfig.getEdgeSize(ArgumentMatchers.anyInt())).thenReturn(10.1f);

        setField(sliderPanel, "isLocked", false);
        setField(sliderPanel, "config", slidrConfig);

        boolean result = sliderPanel.onInterceptTouchEvent(motionEvent);

        assertFalse("Result must be false", result);
    }

    @Test
    public void testOnTouchEvent_whenLocked() throws Exception {
        SliderPanel sliderPanel = Mockito.spy(new SliderPanel(context));
        setField(sliderPanel, "isLocked", true);

        boolean result = sliderPanel.onTouchEvent(motionEvent);

        assertFalse("Result must be false when locked", result);
    }

    @Test
    public void testOnTouchEvent_whenNotLocked() throws Exception {
        SliderPanel sliderPanel = Mockito.spy(new SliderPanel(context));
        setField(sliderPanel, "isLocked", false);

        ViewDragHelper viewDragHelper = Mockito.mock(ViewDragHelper.class);
        setField(sliderPanel, "dragHelper", viewDragHelper);

        boolean result = sliderPanel.onTouchEvent(motionEvent);

        assertTrue("Result must be true when not locked", result);
    }

    @Test
    public void testOnTouchEvent_whenNotLocked_butExceptionInProcessTouchEvent() throws Exception {
        SliderPanel sliderPanel = Mockito.spy(new SliderPanel(context));
        setField(sliderPanel, "isLocked", false);

        ViewDragHelper viewDragHelper = Mockito.mock(ViewDragHelper.class);
        Mockito.doThrow(new IllegalArgumentException()).when(viewDragHelper).processTouchEvent(motionEvent);
        setField(sliderPanel, "dragHelper", viewDragHelper);

        boolean result = sliderPanel.onTouchEvent(motionEvent);

        assertFalse("Result must be false when not locked but exception occured during processTouchEvent()", result);
    }

    /** Replaces the Mockito 1 Whitebox helper that Mockito 5 no longer ships. */
    private static void setField(Object target, String name, Object value) throws Exception {
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException e) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
