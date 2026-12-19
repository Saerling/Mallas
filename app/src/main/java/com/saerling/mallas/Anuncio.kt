package com.saerling.mallas

import android.app.Activity
import android.os.Bundle
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/** El único anuncio de Mallas: un video con recompensa que solo se carga cuando tú lo pides. No personalizado. */
object Anuncio {
    private var iniciado = false

    /** vigente: si ya se canceló (tardó mucho o cerraste la ventana), el video que llegue tarde no se muestra. */
    fun ver(act: Activity, vigente: () -> Boolean, alMostrar: () -> Unit, alGanar: () -> Unit, alTerminar: (ok: Boolean) -> Unit) {
        if (!iniciado) {
            iniciado = true
            MobileAds.setRequestConfiguration(RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T).build())
            MobileAds.initialize(act) {}
        }
        val extras = Bundle().apply { putString("npa", "1") }   // anuncios no personalizados
        val req = AdRequest.Builder().addNetworkExtrasBundle(AdMobAdapter::class.java, extras).build()
        RewardedAd.load(act, BuildConfig.ADMOB_RECOMPENSA, req, object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                if (act.isFinishing || !vigente()) { alTerminar(false); return }
                ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() { alTerminar(true) }
                    override fun onAdFailedToShowFullScreenContent(e: AdError) { alTerminar(false) }
                }
                alMostrar()   // desde aquí ya no corre el límite de espera: el video dura lo que dure
                ad.show(act) { alGanar() }
            }
            override fun onAdFailedToLoad(e: LoadAdError) { alTerminar(false) }
        })
    }
}
