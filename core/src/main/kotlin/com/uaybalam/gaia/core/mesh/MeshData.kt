package com.uaybalam.gaia.core.mesh

class Submesh(val firstIndex: Int, val indexCount: Int, val materialSlot: Int)

class MeshData(
    val positions: FloatArray,
    val normals: FloatArray,
    val uvs: FloatArray,
    val indices: IntArray,
    val submeshes: List<Submesh> = emptyList(),
) {
    val vertexCount: Int get() = positions.size / COMPONENTS
    val triangleCount: Int get() = indices.size / COMPONENTS

    fun part(slot: Int): MeshData? {
        if (submeshes.isEmpty()) return if (slot == 0) this else null
        val runs = submeshes.filter { it.materialSlot == slot }
        if (runs.isEmpty()) return null
        val newIndex = IntArray(vertexCount) { UNUSED }
        var used = 0
        val kept = IntArray(runs.sumOf { it.indexCount })
        var at = 0
        for (run in runs) {
            for (i in run.firstIndex until run.firstIndex + run.indexCount) {
                val old = indices[i]
                if (newIndex[old] == UNUSED) newIndex[old] = used++
                kept[at++] = newIndex[old]
            }
        }
        val keptPositions = FloatArray(used * COMPONENTS)
        val keptNormals = FloatArray(used * COMPONENTS)
        val keptUvs = FloatArray(used * UV_COMPONENTS)
        for (old in 0 until vertexCount) {
            val new = newIndex[old]
            if (new == UNUSED) continue
            positions.copyInto(keptPositions, new * COMPONENTS, old * COMPONENTS, (old + 1) * COMPONENTS)
            normals.copyInto(keptNormals, new * COMPONENTS, old * COMPONENTS, (old + 1) * COMPONENTS)
            uvs.copyInto(keptUvs, new * UV_COMPONENTS, old * UV_COMPONENTS, (old + 1) * UV_COMPONENTS)
        }
        return MeshData(keptPositions, keptNormals, keptUvs, kept)
    }

    companion object {
        private const val COMPONENTS = 3
        private const val UV_COMPONENTS = 2
        private const val UNUSED = -1

        fun concat(meshes: List<MeshData>): MeshData {
            val positions = FloatArray(meshes.sumOf { it.positions.size })
            val normals = FloatArray(meshes.sumOf { it.normals.size })
            val uvs = FloatArray(meshes.sumOf { it.uvs.size })
            val indices = IntArray(meshes.sumOf { it.indices.size })
            var vertexBase = 0
            var at = 0
            for (mesh in meshes) {
                mesh.positions.copyInto(positions, vertexBase * COMPONENTS)
                mesh.normals.copyInto(normals, vertexBase * COMPONENTS)
                mesh.uvs.copyInto(uvs, vertexBase * UV_COMPONENTS)
                for (index in mesh.indices) indices[at++] = index + vertexBase
                vertexBase += mesh.vertexCount
            }
            return MeshData(positions, normals, uvs, indices)
        }
    }
}
