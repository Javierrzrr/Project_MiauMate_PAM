package com.example.miaumate.feature.pets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.miaumate.core.components.InfoChip
import com.example.miaumate.core.components.PetImage
import com.example.miaumate.core.components.StatusBadge
import com.example.miaumate.core.theme.MiauMateTheme
import com.example.miaumate.core.util.formatAgeMonths

/** Kartu hewan untuk daftar (LazyColumn). */
@Composable
fun PetCard(pet: Pet, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(12.dp)) {
            PetImage(
                imageUrl = pet.imageUrl,
                species = pet.species,
                breed = pet.breed,
                contentDescription = "Foto ${pet.name}",
                modifier = Modifier
                    .size(112.dp)
                    .clip(MaterialTheme.shapes.small)
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        pet.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(pet.status)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "${pet.species} • ${pet.breed}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoChip(pet.gender)
                    InfoChip(formatAgeMonths(pet.age))
                }
                Spacer(Modifier.height(8.dp))
                LocationText(pet.location)
            }
        }
    }
}

/** Kartu hewan ringkas untuk rekomendasi horizontal di Home. */
@Composable
fun PetCompactCard(pet: Pet, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.width(168.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box {
            PetImage(
                imageUrl = pet.imageUrl,
                species = pet.species,
                breed = pet.breed,
                contentDescription = "Foto ${pet.name}",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            )
            InfoChip(
                text = pet.gender,
                emphasized = true,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            )
        }
        Column(Modifier.padding(12.dp)) {
            Text(pet.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${pet.breed} • ${formatAgeMonths(pet.age)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            LocationText(pet.location)
        }
    }
}

@Composable
private fun LocationText(location: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Outlined.LocationOn,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.width(4.dp))
        Text(
            location,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal val PreviewPet = Pet(
    id = "preview",
    ownerId = "owner",
    name = "Mochi",
    species = PetSpecies.CAT,
    breed = "Domestik",
    age = 8,
    gender = PetGender.FEMALE,
    description = "Kucing manis yang suka bermain dan sudah divaksin.",
    location = "Bandung",
    status = PetStatus.AVAILABLE
)

@Preview(showBackground = true)
@Composable
private fun PetCardPreview() {
    MiauMateTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PetCard(PreviewPet, onClick = {})
            PetCompactCard(PreviewPet, onClick = {})
        }
    }
}
