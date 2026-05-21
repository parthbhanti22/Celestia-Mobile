package com.example.codex

import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.*
import com.example.api.AstronomyApi
import com.example.api.ApiBody

// Data representation for theoretical articles
data class CodexArticle(
    val id: String,
    val title: String,
    val eraSubtitle: String,
    val summary: String,
    val htmlBody: String
)

@Composable
fun TheoryCodexScreen(
    modifier: Modifier = Modifier
) {
    // 1800s academic articles configuration
    val articles = remember { getCodexArticles() }
    var selectedArticleId by remember { mutableStateOf(articles.first().id) }

    val currentArticle = remember(selectedArticleId) {
        articles.find { it.id == selectedArticleId } ?: articles.first()
    }

    // Modern Real-time Astronomical data states
    var liveBodies by remember { mutableStateOf<List<ApiBody>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isLoading = true
        try {
            val response = AstronomyApi.service.getBodies()
            // Filter prominent bodies to keep display clear and clean
            liveBodies = response.bodies
                .filter { it.isPlanet == true || it.englishName in listOf("Moon", "Sun") }
                .sortedByDescending { it.mass?.massValue ?: 0.0 }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            isLoading = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ParchmentPaper)
            .statusBarsPadding()
    ) {
        // --- 1800s SCHOLAR TITLE BAR ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFEFECE3))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = AcademicCrimson,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "THE THEORETICAL CODEX",
                    color = InkBlack,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    letterSpacing = 1.sp
                )
            }
            Text(
                text = "Compendium of Natural Philosophy, Geometry, & Celestial Fields",
                color = AcademicCrimson,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 11.sp
            )
        }
        HorizontalDivider(color = Color(0xFFC4C0B5), thickness = 1.dp)

        // --- HORIZONTAL ACADEMIC CHIPS SELECTOR ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF0EDE4))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            articles.forEach { article ->
                val isSelected = article.id == selectedArticleId
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isSelected) ParchmentPaper else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) AcademicCrimson else Color(0xFFD4D0C5),
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable { selectedArticleId = article.id }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("codex_chip_${article.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = article.title.split(" ").firstOrNull() ?: article.title,
                        color = if (isSelected) AcademicCrimson else InkBlack.copy(alpha = 0.6f),
                        fontFamily = FontFamily.Serif,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // --- MAIN ARTICLE PARCHMENT LEAF ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.62f)
                .background(ParchmentPaper)
        ) {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        webViewClient = WebViewClient()
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            cacheMode = WebSettings.LOAD_DEFAULT
                        }
                        setBackgroundColor(android.graphics.Color.parseColor("#F7F4EB"))
                    }
                },
                update = { webView ->
                    val fullHtml = buildParchmentHtml(currentArticle)
                    webView.loadDataWithBaseURL("https://localhost", fullHtml, "text/html", "UTF-8", null)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("latex_renderer_webview")
            )
        }

        HorizontalDivider(color = Color(0xFFC4C0B5), thickness = 1.dp)

        // --- LIVE REAL-WORLD EMPIRICAL OBSERVATIONS FOOTER ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFEFECE3))
                .border(androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDCD8CD)))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📡 Live Physical Ephemerides (NASA Systems Connection)",
                    color = AcademicCrimson,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                if (isLoading) {
                    CircularProgressIndicator(color = AcademicCrimson, strokeWidth = 1.5.dp, modifier = Modifier.size(12.dp))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (liveBodies.isEmpty()) {
                Text(
                    text = if (isLoading) "Establishing telemetry with planetary databases..." else "Astronomical database connection offline.",
                    color = InkBlack.copy(alpha = 0.5f),
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 11.sp
                )
            } else {
                var selectedLiveBodyIndex by remember { mutableStateOf(0) }
                val selectedLiveBody = liveBodies.getOrNull(selectedLiveBodyIndex)

                // Scrollable horizontal list of planet selectors
                Box(modifier = Modifier.fillMaxWidth().height(32.dp)) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(liveBodies.size) { index ->
                            val apiBody = liveBodies[index]
                            val isSel = index == selectedLiveBodyIndex
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSel) Color(0xFF8B1E1E) else Color.Transparent)
                                    .border(1.dp, if (isSel) Color(0xFF8B1E1E) else Color(0xFFC4C0B5), RoundedCornerShape(4.dp))
                                    .clickable { selectedLiveBodyIndex = index }
                                    .padding(vertical = 4.dp, horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = apiBody.englishName,
                                    color = if (isSel) Color.White else InkBlack.copy(alpha = 0.8f),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                selectedLiveBody?.let { body ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF7F4EB), RoundedCornerShape(4.dp))
                            .border(1.dp, Color(0xFFE6E2D5), RoundedCornerShape(4.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CLASS: ${if (body.isPlanet == true) "BARYONIC PLANET" else "CELESTIAL SATELLITE"}",
                                color = InkBlack.copy(alpha = 0.5f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = body.englishName.uppercase(),
                                color = AcademicCrimson,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Serif
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Semi-Major Axis: ${String.format("%,.0f km", body.semimajorAxis ?: 0.0)}",
                                color = InkBlack.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Metric Gravity: ${String.format("%.2f m/s²", body.gravity ?: 0.0)}",
                                color = InkBlack,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Serif
                            )
                            body.mass?.let { m ->
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Mass: ${m.massValue}×10^${m.massExponent} kg",
                                    color = InkBlack.copy(alpha = 0.7f),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Mean Radius: ${String.format("%,.0f km", body.meanRadius ?: 0.0)}",
                                color = InkBlack.copy(alpha = 0.5f),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildParchmentHtml(article: CodexArticle): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <style>
            body {
              background-color: #F7F4EB;
              color: #1E1C18;
              font-family: 'Georgia', 'Times New Roman', serif;
              line-height: 1.6;
              margin: 16px;
              padding: 0;
              font-size: 15px;
            }
            h1 {
              color: #8B1E1E;
              font-size: 21px;
              border-bottom: 2px double #8B1E1E;
              padding-bottom: 6px;
              font-weight: normal;
              margin-top: 5px;
            }
            .era-tag {
              font-style: italic;
              color: #6B6554;
              font-size: 11px;
              text-transform: uppercase;
              letter-spacing: 1px;
              margin-bottom: 15px;
            }
            h2 {
              color: #1E1C18;
              font-size: 16px;
              font-weight: bold;
              margin-top: 24px;
              border-bottom: 1px solid #D4D0C5;
              padding-bottom: 3px;
            }
            .equation {
              background-color: #EFECE3;
              padding: 12px;
              border-radius: 4px;
              overflow-x: auto;
              margin: 18px 0;
              border-left: 4px solid #8B1E1E;
              font-size: 15px;
            }
            p {
              margin-bottom: 14px;
              text-align: justify;
            }
            .proof-block {
              font-style: italic;
              color: #4A453A;
              font-size: 13.5px;
              margin-left: 12px;
              border-left: 2px solid #C4C0B5;
              padding-left: 10px;
              margin-top: 10px;
              margin-bottom: 10px;
            }
            .highlight-formula {
              color: #8B1E1E;
              font-family: 'Courier New', monospace;
              font-weight: bold;
            }
          </style>
          <script src="https://polyfill.io/v3/polyfill.min.js?features=es6"></script>
          <script id="MathJax-script" async src="https://cdn.jsdelivr.net/npm/mathjax@3/es5/tex-mml-chtml.js"></script>
        </head>
        <body>
          <h1>${article.title}</h1>
          <div class="era-tag">${article.eraSubtitle}</div>
          ${article.htmlBody}
        </body>
        </html>
    """.trimIndent()
}

// 1800s historical physics articles
fun getCodexArticles(): List<CodexArticle> {
    return listOf(
        CodexArticle(
            id = "kepler",
            title = "I. On Kepler's Laws & Elliptical Geometry",
            eraSubtitle = "Regensburg Astronomical Journal, Anno 1619",
            summary = "Mathematical proof of planetary orbits governed by ellipses and gravitational ratios.",
            htmlBody = """
                <p>Johannes Kepler's mathematical treatise dismantled the Ptolemaic epicycles, proving that the planetary bodies trace flawless ellipses with the parent Star sitting at one of the focal loci.</p>
                
                <h2>The First Law: Elliptical Outlines</h2>
                <p>The distance between the sun and a planet is not a constant, but varies periodically. The geometry of this geodesic curve is expressed elegantly in polar coordinates:</p>
                <div class="equation">
                  \[ r(\theta) = \frac{a(1 - e^2)}{1 + e \cos\theta} \]
                </div>
                <p>Where far-reaching eccentricity \( e \) measures the deformation of our astronomical loop relative to a perfect circular form.</p>
                
                <h2>The Third Law: Harmonic Ratios</h2>
                <p>Kepler's crowning achievement was establishing the harmonic proportion stating that the squares of the orbits periods vary in exact alignment with the cubes of their semi-major axes:</p>
                <div class="equation">
                  \[ T^2 = \left( \frac{4\pi^2}{G(M + m)} \right) a^3 \]
                </div>
                <p>In our sandbox, this harmonic ratio dictates the precise starting speed needed to achieve stable satellite circles without having satellites fly off or plunge into central anchor stars.</p>
                
                <div class="proof-block">
                  <strong>Philosophical Note on Gravity:</strong> Newton later proved Kepler's geometric rules were the direct product of an inverse-square force law in three dimensions: \( F = G \frac{M m}{r^2} \).
                </div>
            """.trimIndent()
        ),
        CodexArticle(
            id = "newton",
            title = "II. Gravitational Fields & Field Equations",
            eraSubtitle = "Philosophiac Naturalis Principia, London, 1687",
            summary = "Comparative study of Newtonian instantaneous pull vs. General Relativity spacetime geometry.",
            htmlBody = """
                <p>Sir Isaac Newton postulated gravity as an instantaneous force line vector acting through the void of space. However, Albert Einstein proved gravity is not a physical pull, but a local distortion of coordinate four-dimensional spacetime.</p>
                
                <h2>Newton's Inverse Square Vector</h2>
                <p>Newton's acceleration field on a test body is determined purely by the mass of the attractor and its coordinate radius distance:</p>
                <div class="equation">
                  \[ \vec{a} = - \sum_{j} \frac{G M_j}{|\vec{r} - \vec{r}_j|^3} (\vec{r} - \vec{r}_j) \]
                </div>
                <p>While extremely stable on medium planetary scales, this classical model breaks down when speeds approach the threshold of light, or when gravity curvatures turn extreme.</p>
                
                <h2>The Einsteinian Curvature Metric</h2>
                <p>General relativity describes gravity as the curvature of spacetime. This geometric warp is described by the legendary Einstein Field Equations:</p>
                <div class="equation">
                  \[ G_{\mu\nu} + \Lambda g_{\mu\nu} = \frac{8\pi G}{c^4} T_{\mu\nu} \]
                </div>
                <p>Where \( g_{\mu\nu} \) is the local spacetime metric and \( T_{\mu\nu} \) acts as the stress-energy tensor injecting mass and energy vectors directly into the cosmic frame.</p>
            """.trimIndent()
        ),
        CodexArticle(
            id = "schwarzschild",
            title = "III. The Schwarzschild Metric & Black Holes",
            eraSubtitle = "Prussian Academy of Sciences, Anno 1916",
            summary = "Karl Schwarzschild's exact vacuum solution to Einstein's equations, creating singulary math.",
            htmlBody = """
                <p>Shortly after Einstein published his field equations, Karl Schwarzschild solved them exactly for an isolated spherically symmetric clump of static mass in a vacuum.</p>
                
                <h2>The Schwarzschild Spacetime Interval</h2>
                <p>The metric for static baryonic geometry is described by the quadratic differential interval:</p>
                <div class="equation">
                  \[ ds^2 = -\left(1 - \frac{2GM}{c^2 r}\right) c^2 dt^2 + \left(1 - \frac{2GM}{c^2 r}\right)^{-1} dr^2 + r^2 d\Omega^2 \]
                </div>
                <p>As the coordinate radius \( r \) shrinks close to the event horizon, the time term \( dt^2 \) approaches zero, bringing coordinate time to an absolute halt from the point of view of an outside observer.</p>
                
                <h2>The Schwarzschild Radius Singularity</h2>
                <p>The event horizon radius \( r_s \) where escape velocity equals light's constant speed is defined by the simple relation:</p>
                <div class="equation">
                  \[ r_s = \frac{2GM}{c^2} \]
                </div>
                <p>Crossing below this threshold collapses the geodesic paths inside, concentrating mass into a zero-volume, infinite-density gravitational singularity.</p>
                
                <div class="proof-block">
                  <strong>In Relativity Simulator:</strong> This is the exact math driving our Schwarzschild time dilation sliders, slowing traveler clocks down to \( 0.00c \) as you slide them closer to \( 1.0 r_s \).
                </div>
            """.trimIndent()
        )
    )
}
