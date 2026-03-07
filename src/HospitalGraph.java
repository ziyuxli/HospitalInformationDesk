import java.util.*;

public class HospitalGraph {
    private Map<String, Map<String, Integer>> adjList = new HashMap<>();

    // 添加科室节点
    public void addDepartment(String deptId) {
        adjList.putIfAbsent(deptId, new HashMap<>());
    }

    // 添加通道（双向）
    public void addCorridor(String from, String to, int distance) {
        adjList.get(from).put(to, distance);
        adjList.get(to).put(from, distance);
    }

    // Dijkstra算法
    public Map<String, Integer> dijkstra(String source) {
        Map<String, Integer> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();   // 记录路径
        PriorityQueue<String> pq = new PriorityQueue<>(
            Comparator.comparingInt(a -> dist.getOrDefault(a, Integer.MAX_VALUE))
        );

        // 初始化
        for (String node : adjList.keySet()) {
            dist.put(node, Integer.MAX_VALUE);
        }
        dist.put(source, 0);
        pq.add(source);

        while (!pq.isEmpty()) {
            String u = pq.poll();
            for (Map.Entry<String, Integer> neighbor : adjList.get(u).entrySet()) {
                String v = neighbor.getKey();
                int weight = neighbor.getValue();
                if (dist.get(u) + weight < dist.get(v)) {
                    dist.put(v, dist.get(u) + weight);
                    prev.put(v, u);
                    pq.add(v);
                }
            }
        }
        return dist;
    }

    // 获取具体路径
    public List<String> getPath(String source, String target) {
        Map<String, Integer> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        PriorityQueue<String> pq = new PriorityQueue<>(
            Comparator.comparingInt(a -> dist.getOrDefault(a, Integer.MAX_VALUE))
        );

        for (String node : adjList.keySet()) dist.put(node, Integer.MAX_VALUE);
        dist.put(source, 0);
        pq.add(source);

        while (!pq.isEmpty()) {
            String u = pq.poll();
            if (u.equals(target)) break;
            for (Map.Entry<String, Integer> neighbor : adjList.get(u).entrySet()) {
                String v = neighbor.getKey();
                int weight = neighbor.getValue();
                if (dist.get(u) + weight < dist.get(v)) {
                    dist.put(v, dist.get(u) + weight);
                    prev.put(v, u);
                    pq.add(v);
                }
            }
        }

        // 回溯路径
        LinkedList<String> path = new LinkedList<>();
        for (String at = target; at != null; at = prev.get(at)) {
            path.addFirst(at);
        }
        return path;
    }
}