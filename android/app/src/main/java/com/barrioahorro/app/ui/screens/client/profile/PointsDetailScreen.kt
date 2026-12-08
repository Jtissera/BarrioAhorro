
package com.barrioahorro.app.ui.screens.client.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.barrioahorro.app.ui.components.ToldoConFranjas
import com.barrioahorro.app.ui.theme.BadgeOrange
import com.barrioahorro.app.ui.theme.BadgeYellow
import com.barrioahorro.app.ui.theme.BadgeYellowText
import com.barrioahorro.app.ui.theme.CardWhite
import com.barrioahorro.app.ui.theme.Cream
import com.barrioahorro.app.ui.theme.InkBlack
import com.barrioahorro.app.ui.theme.OnPrimary
import com.barrioahorro.app.ui.theme.Primary
import com.barrioahorro.app.ui.theme.TertiaryContainer
import com.barrioahorro.app.ui.theme.Tertiary
import com.barrioahorro.app.ui.theme.WarmGray

@Composable
fun PointsDetailScreen(
    onBack: () -> Unit,
    onMyTickets: () -> Unit,
    viewModel: PointsDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        containerColor = Cream,
        topBar = {
            Column(Modifier.statusBarsPadding()) {
                ToldoConFranjas(stripes = 18, height = 12.dp, altColor = Cream)
                Row(
                    Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                    Text(
                        "Tus puntos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = InkBlack,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.Filled.Star, contentDescription = null, tint = Primary, modifier = Modifier.size(20.dp))
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> CircularProgressIndicator(
                    color = Primary,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
                )

                state.error != null -> Column(
                    Modifier.align(Alignment.TopCenter).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(state.error.orEmpty(), color = WarmGray, textAlign = TextAlign.Center)
                    Button(
                        onClick = viewModel::load,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary, contentColor = OnPrimary),
                    ) { Text("Reintentar") }
                }

                else -> PointsContent(state = state, onMyTickets = onMyTickets)
            }
        }
    }
}

@Composable
private fun PointsContent(state: PointsDetailState, onMyTickets: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BalanceCard(state.balance)
        LifetimeCard(state.lifetimePoints)
        RafflesCard(state, onMyTickets)
        HowToEarnCard()
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

private fun pointsLabel(points: Int): String = if (points == 1) "1 punto" else "$points puntos"

@Composable
private fun BalanceCard(balance: Int) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(54.dp).background(TertiaryContainer, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(30.dp).background(BadgeYellowText, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = Tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pointsLabel(balance), fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = InkBlack)
                    Surface(shape = RoundedCornerShape(50), color = BadgeYellow) {
                        Text(
                            "Canjeables",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadgeYellowText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
        Text(
            "Son los puntos que tenés disponibles para canjear cupones y comprar tickets de sorteos.",
            fontSize = 14.sp,
            color = WarmGray,
        )
    }
}

@Composable
private fun LifetimeCard(lifetimePoints: Int) {
    SectionCard {
        Text("Puntos ganados en total", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = InkBlack)
        Text(pointsLabel(lifetimePoints), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Primary)
        Text("Todo lo que sumaste desde que empezaste a usar BarrioAhorro.", fontSize = 14.sp, color = WarmGray)
    }
}

@Composable
private fun RafflesCard(state: PointsDetailState, onMyTickets: () -> Unit) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.ConfirmationNumber, contentDescription = null, tint = Primary, modifier = Modifier.size(20.dp))
            Text(
                if (state.unlocked) "Sorteos desbloqueados" else "Sorteos bloqueados",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = InkBlack,
            )
        }
        if (state.unlocked) {
            Text(
                "Ya podés usar tus puntos para comprar tickets y participar de los sorteos.",
                fontSize = 14.sp,
                color = WarmGray,
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onMyTickets,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Primary, contentColor = OnPrimary),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text("Ver mis tickets", fontWeight = FontWeight.Bold) }
        } else {
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(BadgeOrange)) {
                Box(
                    Modifier
                        .fillMaxWidth(state.unlockProgress)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Primary),
                )
            }
            Text(
                "Te faltan ${pointsLabel(state.pointsToUnlock)} para desbloquearlos (${state.lifetimePoints} de ${state.unlockThreshold}).",
                fontSize = 14.sp,
                color = WarmGray,
            )
        }
    }
}

@Composable
private fun HowToEarnCard() {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.ThumbUp, contentDescription = null, tint = Primary, modifier = Modifier.size(20.dp))
            Text("¿Cómo sumo puntos?", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = InkBlack)
        }
        Text("Ganás puntos con los upvotes que recibís en el foro.", fontSize = 14.sp, color = WarmGray)
    }
}
