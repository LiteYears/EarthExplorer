package com.earthexplorer.app.webview

/**
 * Verified DOM interactions grounded in the live https://www.mapcrunch.com/ markup.
 * Uses evaluateJavascript only — no @JavascriptInterface bridge is exposed to web content.
 */
object MapCrunchScripts {

    /**
     * Reads current MapCrunch UI state: permalink (#link), address (#address or #info-address-first),
     * busy indicator (#busy-button), prev/next availability (#prevnext), option checkboxes,
     * and selected country codes (#countrylist a.country.active).
     */
    const val READ_SNAPSHOT: String = """
        (function() {
            try {
                var isVisible = function(el) {
                    if (!el) return false;
                    var s = window.getComputedStyle(el);
                    return s && s.display !== 'none' && s.visibility !== 'hidden' && el.offsetParent !== null;
                };
                var goBtn = document.getElementById('go-button');
                var busyBtn = document.getElementById('busy-button');
                var prevEl = document.getElementById('prev');
                var nextEl = document.getElementById('next');
                var prevNext = document.getElementById('prevnext');
                var addrEl = document.getElementById('address');
                var firstAddrEl = document.getElementById('info-address-first');
                var linkEl = document.getElementById('link');

                var permalink = '';
                if (linkEl) {
                    try {
                        var oldVal = linkEl.value;
                        if (typeof linkEl.click === 'function') {
                            linkEl.click();
                        }
                        permalink = (linkEl.value || oldVal || '').trim();
                    } catch (e) {
                        permalink = (linkEl.value || '').trim();
                    }
                }

                var address = '';
                var stealthEl = document.getElementById('stealth');
                var isStealth = !!(stealthEl && stealthEl.checked);
                if (!isStealth) {
                    if (addrEl && isVisible(addrEl) && addrEl.textContent) {
                        address = addrEl.textContent.trim();
                    } else if (firstAddrEl && isVisible(firstAddrEl) && firstAddrEl.textContent) {
                        address = firstAddrEl.textContent.trim();
                    } else if (addrEl && addrEl.textContent && addrEl.textContent.trim().length > 0) {
                        address = addrEl.textContent.trim();
                    }
                }

                var activeCountries = [];
                var nodes = document.querySelectorAll('#countrylist a.country.active');
                for (var i = 0; i < nodes.length; i++) {
                    var code = nodes[i].getAttribute('data-code');
                    if (code) activeCountries.push(code);
                }

                var citiesEl = document.getElementById('cities');
                var insideEl = document.getElementById('inside');

                return JSON.stringify({
                    pageUrl: window.location.href || '',
                    permalink: permalink,
                    address: address,
                    isBusy: !!(busyBtn && isVisible(busyBtn)),
                    canPrev: !!(prevNext && isVisible(prevNext) && prevEl && isVisible(prevEl) && !prevEl.classList.contains('disabled')),
                    canNext: !!(prevNext && isVisible(prevNext) && nextEl && isVisible(nextEl) && !nextEl.classList.contains('disabled')),
                    isStealth: isStealth,
                    isUrban: !!(citiesEl && citiesEl.checked),
                    isIndoor: !!(insideEl && insideEl.checked),
                    activeCountries: activeCountries,
                    controlsReady: !!(goBtn || busyBtn)
                });
            } catch (err) {
                return JSON.stringify({ controlsReady: false, pageUrl: window.location.href || '' });
            }
        })();
    """

    /**
     * Triggers MapCrunch's native Go! random-location button (#go-button).
     * Returns "clicked", "busy", or "unavailable".
     */
    const val TRIGGER_RANDOM: String = """
        (function() {
            try {
                var goBtn = document.getElementById('go-button');
                var busyBtn = document.getElementById('busy-button');
                var isVisible = function(el) {
                    if (!el) return false;
                    var s = window.getComputedStyle(el);
                    return s && s.display !== 'none' && s.visibility !== 'hidden';
                };
                if (busyBtn && isVisible(busyBtn)) {
                    return 'busy';
                }
                if (goBtn) {
                    goBtn.click();
                    return 'clicked';
                }
                return 'unavailable';
            } catch (err) {
                return 'unavailable';
            }
        })();
    """

    /**
     * Triggers MapCrunch's native previous panorama link (#prev).
     */
    const val TRIGGER_PREV: String = """
        (function() {
            try {
                var prevEl = document.getElementById('prev');
                var prevNext = document.getElementById('prevnext');
                if (prevEl && prevNext && window.getComputedStyle(prevNext).display !== 'none') {
                    prevEl.click();
                    return 'clicked';
                }
                return 'unavailable';
            } catch (err) {
                return 'unavailable';
            }
        })();
    """

    /**
     * Toggles MapCrunch's own options panel (#options-button) as a safe native fallback.
     */
    const val TOGGLE_SITE_OPTIONS: String = """
        (function() {
            try {
                var btn = document.getElementById('options-button');
                if (btn) {
                    btn.click();
                    return 'clicked';
                }
                return 'unavailable';
            } catch (err) {
                return 'unavailable';
            }
        })();
    """

    /**
     * Toggles a MapCrunch checkbox option (#cities, #inside, #stealth).
     */
    fun toggleOption(elementId: String): String {
        val safeId = when (elementId) {
            "cities", "inside", "stealth" -> elementId
            else -> return "(function(){return 'unavailable';})();"
        }
        return """
            (function() {
                try {
                    var el = document.getElementById('$safeId');
                    if (el) {
                        el.click();
                        return el.checked ? 'on' : 'off';
                    }
                    return 'unavailable';
                } catch (err) {
                    return 'unavailable';
                }
            })();
        """.trimIndent()
    }

    /**
     * Selects a single country in MapCrunch's #countrylist and optionally triggers #go-button.
     * Uses only verified data-code attributes present on mapcrunch.com.
     */
    fun focusCountryAndExplore(countryCode: String): String {
        val safeCode = countryCode.lowercase().filter { it in 'a'..'z' }.take(2)
        if (safeCode.length != 2) return "(function(){return 'unavailable';})();"
        return """
            (function() {
                try {
                    var target = document.querySelector('#countrylist a.country[data-code="$safeCode"]');
                    if (!target) return 'unavailable';
                    var actives = document.querySelectorAll('#countrylist a.country.active');
                    for (var i = 0; i < actives.length; i++) {
                        if (actives[i] !== target) {
                            actives[i].click();
                        }
                    }
                    if (!target.classList.contains('active')) {
                        target.click();
                    }
                    var goBtn = document.getElementById('go-button');
                    if (goBtn) {
                        goBtn.click();
                        return 'clicked';
                    }
                    return 'selected';
                } catch (err) {
                    return 'unavailable';
                }
            })();
        """.trimIndent()
    }

    /**
     * Selects All countries in MapCrunch (#continents a.continent[data-id="0"]) when needed
     * and launches a random exploration.
     */
    const val SELECT_ALL_AND_EXPLORE: String = """
        (function() {
            try {
                var allLink = document.querySelector('#continents a.continent[data-id="0"]');
                var total = document.querySelectorAll('#countrylist a.country').length;
                var active = document.querySelectorAll('#countrylist a.country.active').length;
                if (allLink && active > 0 && active < total) {
                    allLink.click();
                    if (document.querySelectorAll('#countrylist a.country.active').length === 0) {
                        allLink.click();
                    }
                }
                var goBtn = document.getElementById('go-button');
                if (goBtn) {
                    goBtn.click();
                    return 'clicked';
                }
                return 'unavailable';
            } catch (err) {
                return 'unavailable';
            }
        })();
    """

    /**
     * Reads all real metadata exposed by MapCrunch and its active Google Street View
     * panorama object (coordinates, POV, pano ID, View of the Day info, and any
     * visible imagery capture date / copyright label inside #pano).
     * Never fabricates missing values.
     */
    const val READ_DETAILED_METADATA: String = """
        (function() {
            try {
                var isVisible = function(el) {
                    if (!el) return false;
                    var s = window.getComputedStyle(el);
                    return s && s.display !== 'none' && s.visibility !== 'hidden' && el.offsetParent !== null;
                };
                var textOf = function(id) {
                    var el = document.getElementById(id);
                    return (el && el.textContent) ? el.textContent.trim() : '';
                };

                var linkEl = document.getElementById('link');
                var permalink = '';
                if (linkEl) {
                    try {
                        var oldVal = linkEl.value;
                        if (typeof linkEl.click === 'function') linkEl.click();
                        permalink = (linkEl.value || oldVal || '').trim();
                    } catch (e) {
                        permalink = (linkEl.value || '').trim();
                    }
                }

                var stealthEl = document.getElementById('stealth');
                var citiesEl = document.getElementById('cities');
                var insideEl = document.getElementById('inside');
                var isStealth = !!(stealthEl && stealthEl.checked);

                var address = '';
                if (!isStealth) {
                    var addrEl = document.getElementById('address');
                    var firstAddrEl = document.getElementById('info-address-first');
                    if (addrEl && isVisible(addrEl) && addrEl.textContent) {
                        address = addrEl.textContent.trim();
                    } else if (firstAddrEl && isVisible(firstAddrEl) && firstAddrEl.textContent) {
                        address = firstAddrEl.textContent.trim();
                    } else if (addrEl && addrEl.textContent && addrEl.textContent.trim().length > 0) {
                        address = addrEl.textContent.trim();
                    }
                }

                var firstViewEl = document.getElementById('info-firstview');
                var isVotd = !!(firstViewEl && isVisible(firstViewEl));
                var votdTitle = isVotd ? textOf('info-title').replace(/,\s*$/, '') : '';
                var votdDate = isVotd ? textOf('info-date') : '';
                var finderRaw = isVotd ? textOf('info-finder') : '';
                var discoveredBy = finderRaw.replace(/^Discovered by\s*/i, '').trim();

                var activeCountries = [];
                var nodes = document.querySelectorAll('#countrylist a.country.active');
                for (var i = 0; i < nodes.length; i++) {
                    var code = nodes[i].getAttribute('data-code');
                    if (code) activeCountries.push(code);
                }

                var lat = null, lng = null, heading = null, pitch = null, zoom = null;
                var panoId = '', locDesc = '';
                if (typeof window.panorama !== 'undefined' && window.panorama) {
                    try {
                        var pos = window.panorama.getPosition ? window.panorama.getPosition() : null;
                        if (pos && typeof pos.lat === 'function' && typeof pos.lng === 'function') {
                            lat = pos.lat();
                            lng = pos.lng();
                        }
                    } catch (e) {}
                    try {
                        var pov = window.panorama.getPov ? window.panorama.getPov() : null;
                        if (pov) {
                            if (typeof pov.heading === 'number') heading = pov.heading;
                            if (typeof pov.pitch === 'number') pitch = pov.pitch;
                        }
                    } catch (e) {}
                    try {
                        if (window.panorama.getZoom) {
                            var z = window.panorama.getZoom();
                            if (typeof z === 'number') zoom = z;
                        }
                    } catch (e) {}
                    try {
                        if (window.panorama.getPano) panoId = String(window.panorama.getPano() || '');
                    } catch (e) {}
                    try {
                        var loc = window.panorama.getLocation ? window.panorama.getLocation() : null;
                        if (loc && loc.description) locDesc = String(loc.description).trim();
                        else if (loc && loc.shortDescription) locDesc = String(loc.shortDescription).trim();
                    } catch (e) {}
                }

                // Extract visible Street View capture date & copyright text rendered inside #pano
                var captureDate = '';
                var copyright = '';
                var panoContainer = document.getElementById('pano');
                if (panoContainer) {
                    var spans = panoContainer.querySelectorAll('span, div, a, button');
                    var monthYearRe = /\b(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*\s+(20\d{2}|19\d{2})\b/i;
                    for (var j = 0; j < spans.length; j++) {
                        var el = spans[j];
                        if (el.children.length > 0) continue;
                        var t = (el.textContent || '').trim();
                        if (!t || t.length > 90) continue;
                        if (!captureDate) {
                            if (/image\s*capture/i.test(t)) {
                                captureDate = t.replace(/^image\s*capture\s*:?\s*/i, '').trim();
                            } else if (monthYearRe.test(t)) {
                                var m = t.match(monthYearRe);
                                if (m) captureDate = m[0];
                            }
                        }
                        if (!copyright && (t.indexOf('©') !== -1 || /^map data/i.test(t))) {
                            if (t.length <= 64) copyright = t;
                        }
                        if (captureDate && copyright) break;
                    }
                }

                return JSON.stringify({
                    pageUrl: window.location.href || '',
                    permalink: permalink,
                    address: isStealth ? '' : address,
                    locationDescription: isStealth ? '' : locDesc,
                    latitude: isStealth ? null : lat,
                    longitude: isStealth ? null : lng,
                    heading: heading,
                    pitch: pitch,
                    zoom: zoom,
                    panoId: panoId,
                    captureDate: captureDate,
                    copyright: copyright,
                    isViewOfTheDay: isVotd,
                    viewOfTheDayTitle: votdTitle,
                    viewOfTheDayDate: votdDate,
                    discoveredBy: discoveredBy,
                    activeCountries: activeCountries,
                    isStealth: isStealth,
                    isUrban: !!(citiesEl && citiesEl.checked),
                    isIndoor: !!(insideEl && insideEl.checked)
                });
            } catch (err) {
                return JSON.stringify({ pageUrl: window.location.href || '' });
            }
        })();
    """

    /**
     * Injects a stylesheet + DOM walker that keeps #pano full-bleed edge-to-edge and hides
     * every MapCrunch top/bottom bar, logo, social icon, and overlay sibling via
     * opacity:0 + clip-path:inset(100%) + pointer-events:none (NOT display:none), so:
     *  - The unobstructed panorama fills 100% of the screen behind native icons with no cropping
     *    and no added background box.
     *  - All MapCrunch controls (#go-button, #busy-button, #prevnext, #address, #link, #countrylist)
     *    remain in the DOM, clickable via JS, and measurable by offsetParent/display checks.
     *  - Site Options pops back above #pano cleanly when explicitly toggled.
     */
    const val INJECT_CLEAN_CHROME: String = """
        (function() {
            try {
                var styleId = 'ee-clean-chrome-style';
                var existing = document.getElementById(styleId);
                if (!existing) {
                    existing = document.createElement('style');
                    existing.id = styleId;
                    existing.textContent = [
                        'html, body { margin: 0 !important; padding: 0 !important; overflow: hidden !important; background: transparent !important; width: 100% !important; height: 100% !important; }',
                        '.ee-pano-host { z-index: auto !important; transform: none !important; filter: none !important; perspective: none !important; overflow: visible !important; }',
                        '#pano { position: fixed !important; inset: 0 !important; top: 0 !important; left: 0 !important; right: 0 !important; bottom: 0 !important; width: 100vw !important; height: 100vh !important; margin: 0 !important; padding: 0 !important; z-index: 50 !important; }',
                        '.ee-hidden-chrome { opacity: 0 !important; pointer-events: none !important; z-index: -1 !important; clip-path: inset(100%) !important; }',
                        'body.ee-options-open .ee-options-ancestor { opacity: 1 !important; pointer-events: auto !important; z-index: 99990 !important; clip-path: none !important; }',
                        'body.ee-options-open #options, body.ee-options-open #options-menu, body.ee-options-open #options-panel { position: fixed !important; top: 88px !important; left: 12px !important; right: 12px !important; max-height: 68vh !important; overflow-y: auto !important; z-index: 99995 !important; opacity: 1 !important; pointer-events: auto !important; clip-path: none !important; box-shadow: 0 18px 42px rgba(0,0,0,0.65) !important; border-radius: 16px !important; }',
                        '#pano .gm-bundled-control-on-bottom { margin-bottom: var(--ee-bottom-offset, 200px) !important; margin-right: 10px !important; transition: margin-bottom 220ms ease !important; }',
                        '#pano .gmnoprint.gm-style-cc, #pano .gm-style-cc { margin-bottom: var(--ee-cc-offset, 0px) !important; }',
                        '#pano a[href^="https://maps.google.com/maps"] { margin-bottom: var(--ee-cc-offset, 0px) !important; }'
                    ].join('\n');
                    (document.head || document.documentElement).appendChild(existing);
                }

                window.__eeApplyCleanChrome = function() {
                    try {
                        var pano = document.getElementById('pano');
                        if (!pano || !document.body) return;
                        var optionsOpen = document.body.classList.contains('ee-options-open');
                        var optEl = optionsOpen
                            ? (document.getElementById('options') || document.getElementById('options-menu') || document.getElementById('options-panel'))
                            : null;

                        var previousOpt = document.querySelectorAll('.ee-options-ancestor');
                        for (var p = 0; p < previousOpt.length; p++) {
                            previousOpt[p].classList.remove('ee-options-ancestor');
                        }

                        var optAncestors = [];
                        if (optEl) {
                            var oc = optEl;
                            while (oc && oc !== document.body && oc !== document.documentElement) {
                                oc.classList.add('ee-options-ancestor');
                                oc.classList.remove('ee-hidden-chrome');
                                optAncestors.push(oc);
                                oc = oc.parentElement;
                            }
                        }

                        var curr = pano;
                        while (curr && curr !== document.body && curr !== document.documentElement) {
                            var parent = curr.parentElement;
                            if (!parent) break;
                            if (parent !== document.body) {
                                parent.classList.add('ee-pano-host');
                            }
                            var siblings = parent.children;
                            for (var i = 0; i < siblings.length; i++) {
                                var sib = siblings[i];
                                if (sib === curr) continue;
                                if (sib.id === styleId || sib.tagName === 'SCRIPT' || sib.tagName === 'STYLE') continue;
                                if (optionsOpen && optAncestors.indexOf(sib) !== -1) {
                                    sib.classList.remove('ee-hidden-chrome');
                                } else if (optionsOpen && optEl && sib.contains(optEl)) {
                                    sib.classList.remove('ee-hidden-chrome');
                                } else {
                                    sib.classList.add('ee-hidden-chrome');
                                }
                            }
                            curr = parent;
                        }
                    } catch (innerErr) {}
                };

                if (!document.documentElement.style.getPropertyValue('--ee-bottom-offset')) {
                    document.documentElement.style.setProperty('--ee-bottom-offset', '210px');
                }
                document.documentElement.style.setProperty('--ee-cc-offset', '0px');
                window.__eeApplyCleanChrome();

                if (!window.__eeChromeObserver && document.body && typeof MutationObserver !== 'undefined') {
                    window.__eeChromeObserver = new MutationObserver(function() {
                        if (window.__eeApplyCleanChrome) window.__eeApplyCleanChrome();
                    });
                    window.__eeChromeObserver.observe(document.body, { childList: true });
                }
                return 'ok';
            } catch (err) {
                return 'error';
            }
        })();
    """

    /**
     * Adjusts Google Street View's bottom-right compass/zoom clearance dynamically
     * when toggling between normal and fullscreen exploration modes.
     */
    fun setBottomControlOffset(bottomOffsetPx: Int): String = """
        (function() {
            try {
                document.documentElement.style.setProperty('--ee-bottom-offset', '${bottomOffsetPx}px');
                return 'ok';
            } catch (err) {
                return 'error';
            }
        })();
    """.trimIndent()

    /**
     * Marks MapCrunch's native options drawer as elevated above #pano when explicitly opened.
     */
    const val TOGGLE_SITE_OPTIONS_WITH_OVERLAY: String = """
        (function() {
            try {
                var btn = document.getElementById('options-button');
                if (btn) {
                    document.body.classList.toggle('ee-options-open');
                    btn.click();
                    if (window.__eeApplyCleanChrome) window.__eeApplyCleanChrome();
                    return 'clicked';
                }
                return 'unavailable';
            } catch (err) {
                return 'unavailable';
            }
        })();
    """
}
