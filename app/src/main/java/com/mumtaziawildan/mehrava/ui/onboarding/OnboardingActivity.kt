package com.mumtaziawildan.mehrava.ui.onboarding

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.databinding.ActivityOnboardingBinding
import com.mumtaziawildan.mehrava.databinding.ItemOnboardingSlideBinding
import com.mumtaziawildan.mehrava.ui.auth.LoginActivity
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding

    private data class Slide(
        @DrawableRes val imageRes: Int,
        @StringRes val titleRes: Int,
        @StringRes val descRes: Int
    )

    private val slides = listOf(
        Slide(R.drawable.img_onboarding_editorial, R.string.onboard_title_1, R.string.onboard_desc_1),
        Slide(R.drawable.img_hero_wedding, R.string.onboard_title_2, R.string.onboard_desc_2),
        Slide(R.drawable.img_service_placeholder, R.string.onboard_title_3, R.string.onboard_desc_3)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        binding.viewPager.adapter = SlideAdapter(slides)
        setupIndicators(0)

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                setupIndicators(position)
                val isLast = position == slides.lastIndex
                binding.btnNext.setText(if (isLast) R.string.onboard_get_started else R.string.onboard_next)
                binding.btnSkip.visibility = if (isLast) View.INVISIBLE else View.VISIBLE
            }
        })

        binding.btnSkip.setOnClickListener { completeOnboarding() }
        binding.btnNext.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current < slides.lastIndex) {
                binding.viewPager.currentItem = current + 1
            } else {
                completeOnboarding()
            }
        }
    }

    private fun setupIndicators(activeIndex: Int) {
        binding.layoutIndicators.removeAllViews()
        val density = resources.displayMetrics.density
        slides.indices.forEach { index ->
            val dot = View(this).apply {
                val isSelected = index == activeIndex
                val widthDp = if (isSelected) 24 else 8
                val lp = LinearLayout.LayoutParams((widthDp * density).toInt(), (8 * density).toInt()).apply {
                    marginEnd = (6 * density).toInt()
                }
                layoutParams = lp
                setBackgroundResource(R.drawable.bg_status_badge)
                backgroundTintList = android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(
                        this@OnboardingActivity,
                        if (isSelected) R.color.mehrava_primary else R.color.mehrava_border
                    )
                )
            }
            binding.layoutIndicators.addView(dot)
        }
    }

    private fun completeOnboarding() {
        ThemePreferenceManager.markOnboardingCompleted(this)
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private class SlideAdapter(
        private val items: List<Slide>
    ) : RecyclerView.Adapter<SlideAdapter.SlideVH>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SlideVH {
            val binding = ItemOnboardingSlideBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return SlideVH(binding)
        }

        override fun onBindViewHolder(holder: SlideVH, position: Int) {
            val item = items[position]
            holder.binding.ivSlideImage.setImageResource(item.imageRes)
            holder.binding.tvSlideTitle.setText(item.titleRes)
            holder.binding.tvSlideDesc.setText(item.descRes)
        }

        override fun getItemCount(): Int = items.size

        class SlideVH(val binding: ItemOnboardingSlideBinding) : RecyclerView.ViewHolder(binding.root)
    }
}
