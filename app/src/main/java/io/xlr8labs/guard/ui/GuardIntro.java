package io.xlr8labs.guard.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import io.xlr8labs.guard.R;

/**
 * Created by fatminmin on 2015/10/3.
 */
public class GuardIntro extends AppCompatActivity
{
    // title, content, image
    private static final int[][] SLIDES = {
            {R.string.intro_auto_title, R.string.intro_auto_content, R.drawable.intro1},
            {R.string.intro_manual_title, R.string.intro_manual_content, R.drawable.intro2},
            {R.string.intro_tap_icon_title, R.string.intro_tap_icon_content, R.drawable.intro3},
            {R.string.intro_app_detail_title, R.string.intro_app_detail_content, R.drawable.intro4},
            {R.string.intro_url_filtering_title, R.string.intro_url_filtering_content, R.drawable.intro5},
    };

    private static final float INACTIVE_DOT_ALPHA = 0.4f;

    private ViewPager pager;
    private Button next;
    private LinearLayout dots;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intro);

        pager = findViewById(R.id.intro_pager);
        next = findViewById(R.id.intro_next);
        dots = findViewById(R.id.intro_dots);

        pager.setAdapter(new SlideAdapter());
        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener()
        {
            @Override
            public void onPageSelected(int position)
            {
                showPosition(position);
            }
        });

        findViewById(R.id.intro_skip).setOnClickListener(new View.OnClickListener()
        {
            @Override
            public void onClick(View v)
            {
                finish();
            }
        });

        next.setOnClickListener(new View.OnClickListener()
        {
            @Override
            public void onClick(View v)
            {
                if (isLastSlide(pager.getCurrentItem()))
                    finish();
                else
                    pager.setCurrentItem(pager.getCurrentItem() + 1);
            }
        });

        int spacing = getResources().getDimensionPixelSize(R.dimen.intro_dot_spacing);
        for (int i = 0; i < SLIDES.length; i++)
        {
            ImageView dot = new ImageView(this);
            dot.setImageResource(R.drawable.intro_dot);
            dot.setPadding(spacing, 0, spacing, 0);
            dots.addView(dot);
        }

        showPosition(pager.getCurrentItem());
    }

    private void showPosition(int position)
    {
        next.setText(isLastSlide(position) ? R.string.intro_done : R.string.intro_next);

        for (int i = 0; i < dots.getChildCount(); i++)
            dots.getChildAt(i).setAlpha(i == position ? 1f : INACTIVE_DOT_ALPHA);
    }

    private static boolean isLastSlide(int position)
    {
        return position == SLIDES.length - 1;
    }

    private class SlideAdapter extends PagerAdapter
    {
        @Override
        public int getCount()
        {
            return SLIDES.length;
        }

        @Override
        public boolean isViewFromObject(@NonNull View view, @NonNull Object object)
        {
            return view == object;
        }

        @NonNull
        @Override
        public Object instantiateItem(@NonNull ViewGroup container, int position)
        {
            View slide = LayoutInflater.from(container.getContext()).inflate(R.layout.intro_slide, container, false);

            ((TextView) slide.findViewById(R.id.intro_title)).setText(SLIDES[position][0]);
            ((TextView) slide.findViewById(R.id.intro_content)).setText(SLIDES[position][1]);
            ((ImageView) slide.findViewById(R.id.intro_image)).setImageResource(SLIDES[position][2]);

            container.addView(slide);
            return slide;
        }

        @Override
        public void destroyItem(@NonNull ViewGroup container, int position, @NonNull Object object)
        {
            container.removeView((View) object);
        }
    }
}
