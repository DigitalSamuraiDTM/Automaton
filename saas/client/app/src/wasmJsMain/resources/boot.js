'use strict';

let appIsReady = false;
const loaderMotionPreference = window.matchMedia('(prefers-reduced-motion: reduce)');

function syncLoaderMotion() {
    document.querySelectorAll('#boot-loader svg').forEach(svg => {
        const isVisible = getComputedStyle(svg).display !== 'none';
        if (appIsReady || loaderMotionPreference.matches || !isVisible) {
            svg.pauseAnimations();
        } else {
            svg.unpauseAnimations();
        }
    });
}

function appReady() {
    appIsReady = true;
    document.documentElement.classList.add('app-ready');
    syncLoaderMotion();
}

loaderMotionPreference.addEventListener('change', syncLoaderMotion);
syncLoaderMotion();
